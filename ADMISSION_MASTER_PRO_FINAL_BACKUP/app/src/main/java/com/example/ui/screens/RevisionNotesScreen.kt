package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.RevisionNote
import com.example.data.local.RevisionNotesStore
import com.example.ui.components.BengaliEmptyState
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun RevisionNotesScreen(
    onToast: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var notes by remember { mutableStateOf<List<RevisionNote>>(emptyList()) }
    var selectedSubject by remember { mutableStateOf("ALL") }
    var query by remember { mutableStateOf("") }
    var flashcardMode by remember { mutableStateOf(false) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        notes = RevisionNotesStore.loadAll(context)
    }

    val filtered = remember(notes, selectedSubject, query) {
        val q = query.trim().lowercase()
        notes.filter { n ->
            (selectedSubject == "ALL" || n.subject.equals(selectedSubject, true)) &&
                (q.isBlank() ||
                    n.title.lowercase().contains(q) ||
                    n.content.lowercase().contains(q) ||
                    n.tag.lowercase().contains(q))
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
                    modifier = Modifier.testTag("revision_notes_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "কুইক রিভিশন নোটস ও ফ্ল্যাশকার্ড",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "বাংলা, English ও সাধারণ জ্ঞানের শর্টকাট",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("revision_notes_add_btn")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "নতুন নোট যোগ করুন")
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !flashcardMode,
                    onClick = { flashcardMode = false },
                    leadingIcon = { Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("নোট তালিকা") },
                    modifier = Modifier.height(48.dp)
                )
                FilterChip(
                    selected = flashcardMode,
                    onClick = {
                        flashcardMode = true
                        cardIndex = 0
                        flipped = false
                    },
                    leadingIcon = { Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("ফ্ল্যাশকার্ড মোড") },
                    modifier = Modifier.height(48.dp)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    "ALL" to "সব (${notes.size})",
                    "BANGLA" to "বাংলা",
                    "ENGLISH" to "English",
                    "GK" to "সাধারণ জ্ঞান"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedSubject == key,
                        onClick = {
                            selectedSubject = key
                            cardIndex = 0
                            flipped = false
                        },
                        label = { Text(label) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
            if (!flashcardMode) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("সাল, লেখক বা গ্রামার শর্টকাট খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (flashcardMode) {
            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    BengaliEmptyState(
                        icon = Icons.Outlined.Style,
                        title = "কোনো ফ্ল্যাশকার্ড নেই",
                        subtitle = "উপরে + বাটনে চাপ দিয়ে নিজের শর্টকাট নোট যোগ করুন।"
                    )
                }
            } else {
                val safeIdx = cardIndex.coerceIn(0, filtered.lastIndex)
                val card = filtered[safeIdx]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "কার্ড ${safeIdx + 1} / ${filtered.size} • ট্যাপ করে উত্তর দেখুন",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (flipped) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clickable { flipped = !flipped }
                            .testTag("revision_flashcard_surface")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            AnimatedContent(targetState = flipped, label = "flip_note") { isBack ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = if (isBack) "উত্তর / শর্টকাট নোট" else card.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isBack) card.content else card.frontPrompt.ifBlank { card.title },
                                        style = if (isBack) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineSmall,
                                        textAlign = if (isBack) TextAlign.Start else TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                cardIndex = if (safeIdx > 0) safeIdx - 1 else filtered.lastIndex
                                flipped = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("আগেরটি")
                        }
                        Button(
                            onClick = {
                                cardIndex = if (safeIdx < filtered.lastIndex) safeIdx + 1 else 0
                                flipped = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("পরেরটি")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (filtered.isEmpty()) {
                    item {
                        BengaliEmptyState(
                            icon = Icons.Outlined.MenuBook,
                            title = "কোনো নোট পাওয়া যায়নি",
                            subtitle = "খোঁজার শব্দ বদলান অথবা + বাটনে চাপ দিয়ে নিজের নোট যুক্ত করুন।"
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { note ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = when (note.subject) {
                                                    "BANGLA" -> "বাংলা"
                                                    "ENGLISH" -> "English"
                                                    else -> "GK"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = note.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (!note.isBuiltIn) {
                                        IconButton(
                                            onClick = {
                                                val updated = notes.filterNot { it.id == note.id }
                                                notes = updated
                                                scope.launch {
                                                    RevisionNotesStore.saveCustomNotes(context, updated)
                                                    onToast("নোট মুছে ফেলা হয়েছে।")
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "নোট মুছুন",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = note.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (note.tag.isNotBlank()) {
                                    Text(
                                        text = "#${note.tag}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    if (showAddDialog) {
        var subject by remember { mutableStateOf("BANGLA") }
        var title by remember { mutableStateOf("") }
        var prompt by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var tag by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("নতুন রিভিশন নোট", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("BANGLA" to "বাংলা", "ENGLISH" to "English", "GK" to "GK").forEach { (k, l) ->
                            FilterChip(
                                selected = subject == k,
                                onClick = { subject = k },
                                label = { Text(l) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("শিরোনাম *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("ফ্ল্যাশকার্ড প্রশ্ন (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("মূল নোট / শর্টকাট *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tag,
                        onValueChange = { tag = it },
                        label = { Text("ট্যাগ (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && content.isNotBlank(),
                    onClick = {
                        val added = RevisionNote(
                            id = "user_${UUID.randomUUID().toString().take(10)}",
                            subject = subject,
                            title = title.trim(),
                            frontPrompt = prompt.trim().ifBlank { title.trim() },
                            content = content.trim(),
                            tag = tag.trim(),
                            isBuiltIn = false
                        )
                        val updated = listOf(added) + notes
                        notes = updated
                        scope.launch {
                            RevisionNotesStore.saveCustomNotes(context, updated)
                            onToast("নতুন রিভিশন নোট সংরক্ষিত হয়েছে!")
                        }
                        showAddDialog = false
                    }
                ) { Text("সংরক্ষণ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("বাতিল") }
            }
        )
    }
}
