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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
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

private enum class VocabViewMode(val labelBn: String) {
    LIST("তালিকা"),
    FLASHCARD("কার্ড"),
    QUIZ("কুইজ"),
    SPEED_DRILL("স্পিড ড্রিল")
}

private data class MiniQuizQuestion(
    val entry: VocabEntry,
    val options: List<String>,
    val correctIndex: Int
)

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
    modifier: Modifier = Modifier
) {
    var selectedDay by remember(initialDay) { mutableIntStateOf(initialDay.coerceIn(0, 20)) } // 0 = All, 1..16 = Day, 17..20 = Revision
    var selectedCategory by remember { mutableStateOf("সব") }
    var searchQuery by remember { mutableStateOf("") }
    var bookmarkedOnly by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf(VocabViewMode.LIST) }

    var showAddWordDialog by remember { mutableStateOf(false) }
    var showCreateDeckDialog by remember { mutableStateOf(false) }
    var showVocabExamDialog by remember { mutableStateOf(false) }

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
            // Top Summary Header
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
                                text = "২০ দিনের ভোকাবুলারি",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "মোট ${allVocab.size}টি শব্দ • বুকমার্ক $totalBookmarked টি",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        ProgressRing(
                            progress = if (allVocab.isEmpty()) 0f else totalMastered.toFloat() / allVocab.size.toFloat(),
                            size = 58.dp,
                            strokeWidth = 6.dp,
                            centerTop = "$totalMastered",
                            centerBottom = "আয়ত্ত"
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Accent toggle + Deck create + Mode tabs
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.padding(2.dp)) {
                                VocabAccent.entries.forEach { opt ->
                                    val sel = opt == accent
                                    Surface(
                                        color = if (sel) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onToggleAccent(opt) }
                                            .testTag("vocab_accent_${opt.name.lowercase()}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp)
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
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = { showVocabExamDialog = true },
                            enabled = filteredEntries.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("vocab_start_exam_button")
                        ) {
                            Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("পরীক্ষা", maxLines = 1)
                        }
                        Spacer(Modifier.width(6.dp))
                        OutlinedButton(
                            onClick = { showCreateDeckDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("create_vocab_deck_button")
                        ) {
                            Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ডেক", maxLines = 1)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Mode Switcher
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VocabViewMode.entries.forEach { mode ->
                            val selected = mode == viewMode
                            val icon = when (mode) {
                                VocabViewMode.LIST -> Icons.Outlined.ViewList
                                VocabViewMode.FLASHCARD -> Icons.Outlined.Style
                                VocabViewMode.QUIZ -> Icons.Outlined.Quiz
                                VocabViewMode.SPEED_DRILL -> Icons.Outlined.Bolt
                            }
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewMode = mode }
                                    .testTag("vocab_mode_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = mode.labelBn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Day 1-20 Chips Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedDay == 0,
                        onClick = { selectedDay = 0 },
                        label = { Text("সব (${allVocab.size})") },
                        modifier = Modifier
                            .height(48.dp)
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
                                text = if (meta.isRevision) "রিভিশন D${meta.dayNumber}" else "D${meta.dayNumber}",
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
                            .testTag("vocab_day_${meta.dayNumber}")
                    )
                }
            }

            // Day Meta Banner + One-Tap Practice Mode Visual Illustration Generator
            if (selectedDayMeta != null || vocabBatchProgress.isRunning) {
                Surface(
                    color = if (selectedDayMeta?.isRevision == true)
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    else
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = if (selectedDayMeta?.isRevision == true) Icons.Outlined.Layers else Icons.Outlined.CollectionsBookmark,
                                contentDescription = null,
                                tint = if (selectedDayMeta?.isRevision == true) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedDayMeta != null) "Day ${selectedDayMeta.dayNumber}: ${selectedDayMeta.titleBn}"
                                    else "সব দিনের ভোকাবুলারি",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (selectedDayMeta != null)
                                        "ক্রমিক ${selectedDayMeta.rangeLabel} • ${filteredEntries.size}টি শব্দ • পরীক্ষায় ছবি থাকবে না"
                                    else "${filteredEntries.size}টি শব্দ • পরীক্ষায় ছবি থাকবে না",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (vocabBatchProgress.isRunning) {
                                TextButton(
                                    onClick = onCancelBatchDayImages,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("vocab_batch_cancel_btn")
                                ) {
                                    Text("থামান", color = MaterialTheme.colorScheme.error)
                                }
                            } else if (filteredEntries.isNotEmpty() && viewMode != VocabViewMode.QUIZ && viewMode != VocabViewMode.SPEED_DRILL) {
                                OutlinedButton(
                                    onClick = {
                                        val missingEntries = filteredEntries.filter { bundledVocabDrawableFor(it) == null }
                                        onStartBatchDayImages(missingEntries, emptySet())
                                    },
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
                        }
                        if (vocabBatchProgress.isRunning && vocabBatchProgress.total > 0) {
                            LinearProgressIndicator(
                                progress = {
                                    (vocabBatchProgress.done.toFloat() / vocabBatchProgress.total.toFloat()).coerceIn(0f, 1f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "প্র্যাকটিস ছবি তৈরি হচ্ছে (${vocabBatchProgress.done}/${vocabBatchProgress.total}): ${vocabBatchProgress.currentWord}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            // Search + Category Filter Bar
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vocab_search_input")
                )

                Spacer(Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = bookmarkedOnly,
                        onClick = { bookmarkedOnly = !bookmarkedOnly },
                        leadingIcon = {
                            Icon(
                                if (bookmarkedOnly) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("বুকমার্ক") },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("vocab_filter_bookmarked")
                    )
                    val cats = listOf("সব") + StudyCurriculum.vocabCategories
                    cats.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, maxLines = 1) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Main View Content
            AnimatedContent(
                targetState = viewMode,
                label = "vocab_mode_content",
                modifier = Modifier.weight(1f)
            ) { mode ->
                when (mode) {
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

private val BUNDLED_VOCAB_DRAWABLES: List<Pair<String, Int>> = listOf(
    "marry to" to R.drawable.img_vocab_marry_to_1798143913171,
    "stare at" to R.drawable.img_vocab_stare_at_1798143913878,
    "put up with" to R.drawable.img_vocab_put_up_with_1798143915228,
    "concealed with" to R.drawable.img_vocab_concealed_with_1798143914524,
    "angry with" to R.drawable.img_vocab_angry_with_1798143916105,
    "angry at" to R.drawable.img_vocab_angry_at_1798146042129,
    "remind of" to R.drawable.img_vocab_remind_of_1798146041530,
    "blessed with" to R.drawable.img_vocab_blessed_with_1798146042857,
    "insist on" to R.drawable.img_vocab_insist_on_1798146042271,
    "wrapped in" to R.drawable.img_vocab_wrapped_in_1798146042259,
    "in year/week" to R.drawable.img_vocab_in_year_week_1798146071251,
    "reconciliation to" to R.drawable.img_vocab_reconciliation_to_1798146070821,
    "attention to" to R.drawable.img_vocab_attention_to_1798146071669,
    "renewed / famous" to R.drawable.img_vocab_famous_for_1798146071276,
    "renowned" to R.drawable.img_vocab_famous_for_1798146071276,
    "conversant with" to R.drawable.img_vocab_conversant_with_1798146071549,
    "beyond this point" to R.drawable.img_vocab_beyond_point_1798146092853,
    "in front of" to R.drawable.img_vocab_in_front_of_1798146092339,
    "on time" to R.drawable.img_vocab_on_time_1798146093637,
    "in time" to R.drawable.img_vocab_in_time_1798146093218,
    "sympathize" to R.drawable.img_vocab_sympathize_with_1798146093029,
    "interest in" to R.drawable.img_vocab_interest_in_1798146385122,
    "slide into" to R.drawable.img_vocab_slide_into_1798146385035,
    "familiar with" to R.drawable.img_vocab_familiar_with_1798146385914,
    "divided into" to R.drawable.img_vocab_divided_into_1798146387610,
    "opposite to" to R.drawable.img_vocab_opposite_to_1798146386056,
    "on tv" to R.drawable.img_vocab_on_tv_1798146450348,
    "dawned on" to R.drawable.img_vocab_dawned_on_1798146450900,
    "ponder" to R.drawable.img_vocab_ponder_on_1798146451320,
    "instead of" to R.drawable.img_vocab_instead_of_1798146450973,
    "difference between" to R.drawable.img_vocab_difference_between_1798146450936,
    "difference among" to R.drawable.img_vocab_difference_among_1798146845291,
    "parted from" to R.drawable.img_vocab_parted_from_1798146846318,
    "acquitted of" to R.drawable.img_vocab_acquitted_of_1798146845263,
    "take over" to R.drawable.img_vocab_take_over_1798146848441,
    "reduce to" to R.drawable.img_vocab_reduce_to_1798146870268,
    "blame on" to R.drawable.img_vocab_blame_on_1798146872461,
    "solution to" to R.drawable.img_vocab_solution_to_1798146870644,
    "defend against" to R.drawable.img_vocab_defend_against_1798146871078,
    "lies on" to R.drawable.img_vocab_lies_on_1798146873576,
    "departed from" to R.drawable.img_vocab_departed_from_1798146871574,
    "discourage from" to R.drawable.img_vocab_discourage_from_1798147134743,
    "escape from" to R.drawable.img_vocab_escape_from_1798147135604,
    "discrimination-against" to R.drawable.img_vocab_discrimination_against_1798147134346,
    "originate from" to R.drawable.img_vocab_originate_from_1798147137432,
    "welcome to" to R.drawable.img_vocab_welcome_to_1798147135958,
    "excuse" to R.drawable.img_vocab_excuse_for_1798147135749,
    "led to" to R.drawable.img_vocab_led_to_1798147136845,
    "smile on" to R.drawable.img_vocab_smile_on_1798147137102,
    "suffer from" to R.drawable.img_vocab_suffer_from_1798147137604,
    "retired from" to R.drawable.img_vocab_retired_from_1798147140159,
    "refrain" to R.drawable.img_vocab_refrain_from_1798147161221,
    "agree/accord" to R.drawable.img_vocab_agree_with_1798147161423,
    "agree/assented" to R.drawable.img_vocab_agree_to_1798147163575,
    "ran into debt" to R.drawable.img_vocab_ran_into_debt_1798147163255,
    "proud" to R.drawable.img_vocab_proud_of_1798147163802,
    "pride in" to R.drawable.img_vocab_pride_in_1798147163773,
    "fantasize about" to R.drawable.img_vocab_fantasize_about_1798147163771,
    "detrimental" to R.drawable.img_vocab_detrimental_to_1798147164128,
    "depend" to R.drawable.img_vocab_depend_on_1798147164625,
    "descend on" to R.drawable.img_vocab_descend_on_1798147164642,
    "confine to" to R.drawable.img_vocab_confine_to_1798147186114,
    "entrusted with" to R.drawable.img_vocab_entrusted_with_1798147187429,
    "true to" to R.drawable.img_vocab_true_to_1798147187205,
    "allude to" to R.drawable.img_vocab_allude_to_1798147187361,
    "opted for" to R.drawable.img_vocab_opted_for_1798147188013,
    "at the end of the month" to R.drawable.img_vocab_end_of_month_1798147187825,
    "cut down" to R.drawable.img_vocab_cut_down_1798147189023,
    "check in" to R.drawable.img_vocab_check_in_1798147264798,
    "difficult to" to R.drawable.img_vocab_difficult_to_1798147189339,
    "appeal for" to R.drawable.img_vocab_appeal_for_1798147612622,
    "akin to" to R.drawable.img_vocab_akin_to_1798147612418,
    "focus on" to R.drawable.img_vocab_focus_on_1798147614033,
    "frown upon" to R.drawable.img_vocab_frown_upon_1798147614633,
    "look into" to R.drawable.img_vocab_look_into_1798147615473,
    "look up" to R.drawable.img_vocab_look_up_1798147614071,
    "look after" to R.drawable.img_vocab_look_after_1798147613898,
    "distinguish between" to R.drawable.img_vocab_distinguish_between_1798147614603,
    "import into" to R.drawable.img_vocab_import_into_1798147615065,
    "export to" to R.drawable.img_vocab_export_to_1798204875566,
    "blushed with shame" to R.drawable.img_vocab_blushed_shame_1798204876621,
    "conscious/aware of" to R.drawable.img_vocab_conscious_of_1798204876436,
    "accomplished/expert in" to R.drawable.img_vocab_expert_in_1798204875491,
    "affiliated with" to R.drawable.img_vocab_affiliated_with_1798204877402,
    "commence on" to R.drawable.img_vocab_commence_on_1798204877443,
    "adhere/inclination/heed to" to R.drawable.img_vocab_adhere_to_1798204877621,
    "negligent in" to R.drawable.img_vocab_negligent_in_1798204877543,
    "responsible to" to R.drawable.img_vocab_responsible_to_1798204877019,
    "responsible for" to R.drawable.img_vocab_responsible_for_1798204877719,
    "supplied with" to R.drawable.img_vocab_supplied_with_1798204894344,
    "ten to one" to R.drawable.img_vocab_ten_to_one_1798204892197,
    "skim through" to R.drawable.img_vocab_skim_through_1798204893631,
    "at an hour" to R.drawable.img_vocab_at_an_hour_1798204893678,
    "component of" to R.drawable.img_vocab_component_of_1798204894391,
    "laugh/jeer/exulted at" to R.drawable.img_vocab_laugh_at_1798204894928,
    "call of -cancel" to R.drawable.img_vocab_call_off_1798204894670,
    "intrude/break into" to R.drawable.img_vocab_intrude_into_1798204895328,
    "prompt in" to R.drawable.img_vocab_prompt_in_1798204895593,
    "dispense with" to R.drawable.img_vocab_dispense_with_1798204895677,
    "truimph over" to R.drawable.img_vocab_triumph_over_1798204912107,
    "turn up" to R.drawable.img_vocab_turn_up_1798204912839,
    "form of/kind of" to R.drawable.img_vocab_form_of_1798204912438,
    "comming toward" to R.drawable.img_vocab_coming_toward_1798204928410,
    "devoted/heed to" to R.drawable.img_vocab_devoted_to_1798204913757,
    "appoint to" to R.drawable.img_vocab_appoint_to_1798204914154,
    "cure of" to R.drawable.img_vocab_cure_of_1798204927347,
    "guess about" to R.drawable.img_vocab_guess_about_1798204985728,
    "drop off" to R.drawable.img_vocab_drop_off_1798205283476,
    "right to" to R.drawable.img_vocab_right_to_1798205284359,
    "ashamed of" to R.drawable.img_vocab_ashamed_of_1798205284335,
    "vested with" to R.drawable.img_vocab_vested_with_1798205284338,
    "sit for exam" to R.drawable.img_vocab_sit_for_exam_1798205285177,
    "accustomed/used to" to R.drawable.img_vocab_accustomed_to_1798205284570,
    "behind the tree" to R.drawable.img_vocab_behind_tree_1798205285451,
    "succumb to" to R.drawable.img_vocab_succumb_to_1798205285675,
    "delve into" to R.drawable.img_vocab_delve_into_1798205367633,
    "believe in" to R.drawable.img_vocab_believe_in_1798205368190,
    "on internet" to R.drawable.img_vocab_on_internet_1798205368749,
    "good at /quick at" to R.drawable.img_vocab_good_at_1798205369801,
    "bad at/deficient in" to R.drawable.img_vocab_bad_at_1798205369398,
    "die for" to R.drawable.img_vocab_die_for_1798205369120,
    "die of" to R.drawable.img_vocab_die_of_1798205370520,
    "die by" to R.drawable.img_vocab_die_by_1798205372624,
    "die from overeating" to R.drawable.img_vocab_die_from_overeating_1798205456914,
    "put/blow out" to R.drawable.img_vocab_put_out_fire_1798205457270,
    "hanker after" to R.drawable.img_vocab_hanker_after_1798205457375,
    "presented with" to R.drawable.img_vocab_presented_with_1798205457554,
    "sense of" to R.drawable.img_vocab_sense_of_1798205457781,
    "complain to" to R.drawable.img_vocab_complain_to_1798205458152,
    "annoyed/angry-at" to R.drawable.img_vocab_annoyed_at_1798205459414,
    "on 15 august" to R.drawable.img_vocab_on_date_at_time_1798205460439,
    "comment/remark on" to R.drawable.img_vocab_comment_on_1798205555757,
    "lapsed into" to R.drawable.img_vocab_lapsed_into_1798205555051,
    "invest in" to R.drawable.img_vocab_invest_in_1798205555640,
    "prejudice against" to R.drawable.img_vocab_prejudice_against_1798205557586,
    "debarred from" to R.drawable.img_vocab_debarred_from_1798205557790,
    "result in" to R.drawable.img_vocab_result_in_1798205556688,
    "complice in" to R.drawable.img_vocab_accomplice_in_1798205557696,
    "part of" to R.drawable.img_vocab_part_of_1798205558477,
    "last for long" to R.drawable.img_vocab_d3_last_for_long_1798205903002,
    "immune to" to R.drawable.img_vocab_d3_immune_to_1798205902744,
    "keen on" to R.drawable.img_vocab_d3_keen_on_1798205905037,
    "confusion about" to R.drawable.img_vocab_d3_confusion_about_1798205904378,
    "consist of" to R.drawable.img_vocab_d3_consist_of_1798205904650,
    "on foot" to R.drawable.img_vocab_d3_on_foot_1798205905956,
    "by far" to R.drawable.img_vocab_d3_by_far_1798205905042,
    "charged with" to R.drawable.img_vocab_d3_charged_with_1798205907040,
    "witness to" to R.drawable.img_vocab_d3_witness_to_1798205905342,
    "dispensed with" to R.drawable.img_vocab_d3_dispensed_with_1798205998287,
    "oppose to" to R.drawable.img_vocab_d3_oppose_to_1798205998392,
    "due to" to R.drawable.img_vocab_d3_due_to_1798206000510,
    "coincide with" to R.drawable.img_vocab_d3_coincide_with_1798205999127,
    "get on with" to R.drawable.img_vocab_d3_get_on_with_1798206000170,
    "in general" to R.drawable.img_vocab_d3_in_general_1798206000044,
    "closest in" to R.drawable.img_vocab_d3_closest_in_1798205999587,
    "impressed by" to R.drawable.img_vocab_d3_impressed_by_1798206001627,
    "expose to" to R.drawable.img_vocab_d3_expose_to_1798279564967,
    "marvel/surprise/astonished at" to R.drawable.img_vocab_d3_astonished_at_1798279565930,
    "at a great speed" to R.drawable.img_vocab_d3_great_speed_1798279565081,
    "in the highway" to R.drawable.img_vocab_d3_on_highway_1798279565776,
    "generalize from" to R.drawable.img_vocab_d3_generalize_from_1798279565826,
    "affection for" to R.drawable.img_vocab_d3_affection_for_1798279580751,
    "infested with" to R.drawable.img_vocab_d3_infested_with_1798279581487,
    "yeild to" to R.drawable.img_vocab_d3_yield_to_1798279581998,
    "yield to" to R.drawable.img_vocab_d3_yield_to_1798279581998,
    "enthusiasm for" to R.drawable.img_vocab_d3_enthusiasm_for_1798279582441,
    "alternative to" to R.drawable.img_vocab_d3_alternative_to_1798279582220,
    "climed over" to R.drawable.img_vocab_d3_climbed_over_1798306566818,
    "climbed over" to R.drawable.img_vocab_d3_climbed_over_1798306566818,
    "notice of" to R.drawable.img_vocab_d3_notice_of_1798306566562,
    "ran along the road" to R.drawable.img_vocab_d3_ran_along_road_1798306567177,
    "allergic to" to R.drawable.img_vocab_d3_allergic_to_1798306567627,
    "pie for" to R.drawable.img_vocab_d3_penalty_for_1798306568337,
    "penalty for" to R.drawable.img_vocab_d3_penalty_for_1798306568337,
    "conspicuous for" to R.drawable.img_vocab_d3_conspicuous_for_1798306567753,
    "enowed with" to R.drawable.img_vocab_d3_endowed_with_1798306581340,
    "endowed with" to R.drawable.img_vocab_d3_endowed_with_1798306581340,
    "arrived at" to R.drawable.img_vocab_d3_arrived_at_1798306581489,
    "liking/eminence/fondness for" to R.drawable.img_vocab_d3_fondness_for_1798306581732,
    "by → anytime" to R.drawable.img_vocab_d3_by_time_1798306582135,
    "beneath" to R.drawable.img_vocab_d3_beneath_1798306582207,
    "guilty of" to R.drawable.img_vocab_d3_guilty_of_1798306583451,
    "conform to" to R.drawable.img_vocab_d3_conform_to_1798306583164,
    "resolve to" to R.drawable.img_vocab_d3_resolve_to_1798306583740,
    "related to" to R.drawable.img_vocab_d3_related_to_1798306583984,
    "pleased at" to R.drawable.img_vocab_d3_pleased_at_1798306585180,
    "short of" to R.drawable.img_vocab_d3_short_of_1798306605364,
    "authority on" to R.drawable.img_vocab_d3_authority_on_1798306605605,
    "admit of" to R.drawable.img_vocab_d3_admit_of_1798306606639,
    "defer/prohibited from" to R.drawable.img_vocab_d3_prohibited_from_1798306606844,
    "prevent from" to R.drawable.img_vocab_d3_prevent_from_1798306606476,
    "fall into" to R.drawable.img_vocab_d3_fall_into_1798306607160,
    "belong to" to R.drawable.img_vocab_d3_belong_to_1798306626780,
    "leave of" to R.drawable.img_vocab_d3_leave_of_1798306608024,
    "far beyond means" to R.drawable.img_vocab_d3_far_beyond_means_1798306608939,
    "come about" to R.drawable.img_vocab_d3_come_about_1798306608956,
    "inquiry into" to R.drawable.img_vocab_d3_inquiry_into_1798306639824,
    "fun of" to R.drawable.img_vocab_d3_fun_of_1798306640537,
    "amenable/bound to" to R.drawable.img_vocab_d3_bound_to_1798306641440,
    "for sale" to R.drawable.img_vocab_d3_for_sale_1798306640933,
    "hand in hand" to R.drawable.img_vocab_d3_hand_in_hand_1798306642285,
    "guard against" to R.drawable.img_vocab_d3_guard_against_1798306641909,
    "for years" to R.drawable.img_vocab_d3_for_ages_1798306642344,
    "built of" to R.drawable.img_vocab_d3_built_of_1798306642665,
    "preside over" to R.drawable.img_vocab_d3_preside_over_1798306656775,
    "in reply" to R.drawable.img_vocab_d3_in_reply_1798306656710,
    "in dispensable to" to R.drawable.img_vocab_d3_indispensable_to_1798306657540,
    "indispensable to" to R.drawable.img_vocab_d3_indispensable_to_1798306657540,
    "obstacle to" to R.drawable.img_vocab_d3_obstacle_to_1798306658912,
    "conducive/beneficial to" to R.drawable.img_vocab_d3_beneficial_to_1798306659203,
    "hand over" to R.drawable.img_vocab_d3_hand_over_1798306658604,
    "remedy for" to R.drawable.img_vocab_d3_remedy_for_1798306658799
)

private fun bundledVocabDrawableFor(entry: VocabEntry): Int? {
    val key = entry.word.trim().lowercase()
    return BUNDLED_VOCAB_DRAWABLES.firstOrNull { (prefix, _) ->
        if (prefix == "look up" || prefix == "fall into") key == prefix else key.startsWith(prefix)
    }?.second
}

@Composable
private fun VocabVisualCardSection(
    entry: VocabEntry,
    state: AiImageState,
    onCheckCached: (String) -> Unit,
    onGenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bundledRes = remember(entry.word) { bundledVocabDrawableFor(entry) }
    if (bundledRes != null) {
        val previewPainter = if (LocalInspectionMode.current) painterResource(bundledRes) else null
        Column(modifier = modifier.fillMaxWidth()) {
            AsyncImage(
                model = bundledRes,
                contentDescription = "${entry.word} অর্থের দৃশ্যমান ছবি",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "ভিজ্যুয়াল মেমোরি কার্ড • ${entry.meaning}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        return
    }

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
                    text = "পরীক্ষা মোডে কোনো ছবি দেখানো হবে না — শুধু শব্দ এবং ৪টি বাংলা অর্থের অপশন থাকবে।",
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
        val distractorSource = if (allVocab.size >= 8) allVocab else pool
        pool.shuffled().take(10).map { target ->
            val distractors = distractorSource
                .filter { it.id != target.id && it.meaning != target.meaning }
                .shuffled()
                .map { it.meaning }
                .distinct()
                .take(3)
            val options = (distractors + target.meaning).shuffled()
            MiniQuizQuestion(
                entry = target,
                options = options,
                correctIndex = options.indexOf(target.meaning)
            )
        }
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
                                text = q.entry.word,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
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
                            if (q.entry.errata.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "ব্যাখ্যা / নোট: ${q.entry.errata}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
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
                    Text(
                        text = "সঠিক বাংলা অর্থ নির্বাচন করুন",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(onClick = { onSpeak(current.entry.word) }) {
                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "উচ্চারণ শুনুন")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = current.entry.word,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(16.dp))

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

                if (chosenIdx != null && current.entry.errata.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "✎ ${current.entry.errata}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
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
