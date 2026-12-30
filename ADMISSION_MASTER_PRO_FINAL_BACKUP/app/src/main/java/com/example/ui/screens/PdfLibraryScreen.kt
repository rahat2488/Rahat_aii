package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Question
import com.example.data.model.Subject
import com.example.data.model.VaultFile
import com.example.ui.components.BengaliEmptyState
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.util.QuestionSheetPdfExporter

@Composable
fun PdfLibraryScreen(
    vaultFiles: List<VaultFile>,
    questions: List<Question>,
    bookmarkedPdfIds: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onPracticeFile: (title: String, pool: List<Question>) -> Unit,
    onOpenRevisionNotes: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") } // ALL, BOOKMARKED, PDF, BANGLA, ENGLISH, GK

    val questionsByVault = remember(questions) {
        questions.filter { it.vaultFileId.isNotBlank() }.groupBy { it.vaultFileId }
    }

    val filteredFiles = remember(vaultFiles, query, selectedFilter, bookmarkedPdfIds) {
        val qLower = query.trim().lowercase()
        vaultFiles.filter { vf ->
            val matchQuery = qLower.isBlank() ||
                vf.title.lowercase().contains(qLower) ||
                vf.fileName.lowercase().contains(qLower)
            val matchFilter = when (selectedFilter) {
                "BOOKMARKED" -> vf.id in bookmarkedPdfIds
                "PDF" -> vf.fileType.equals("PDF", ignoreCase = true) || vf.fileName.endsWith(".pdf", ignoreCase = true)
                "BANGLA", "ENGLISH", "GK" -> vf.subject.equals(selectedFilter, ignoreCase = true)
                else -> true
            }
            matchQuery && matchFilter
        }.sortedByDescending { it.id in bookmarkedPdfIds }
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
                    modifier = Modifier.testTag("pdf_lib_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PDF লাইব্রেরি ও স্টাডি নোটস",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "মোট রিসোর্স: ${vaultFiles.size}টি • বুকমার্ক: ${bookmarkedPdfIds.size}টি",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "pdf_header_tools") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = BurgundyRoyal)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "বিষয়ভিত্তিক সংক্ষিপ্ত নোটস",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "অফলাইন রিভিশন নোট ও সূত্রাবলি সরাসরি পড়ুন।",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenRevisionNotes,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp).testTag("open_revision_notes_from_pdf")
                            ) {
                                Text("খুলুন")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("PDF বা প্রশ্নপত্রের নাম খুঁজুন...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(
                            "ALL" to "সব (${vaultFiles.size})",
                            "BOOKMARKED" to "বুকমার্ক (${bookmarkedPdfIds.size})",
                            "PDF" to "PDF ফাইল",
                            "BANGLA" to "বাংলা",
                            "ENGLISH" to "English",
                            "GK" to "সাধারণ জ্ঞান"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = selectedFilter == key,
                                onClick = { selectedFilter = key },
                                label = { Text(label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }

            if (filteredFiles.isEmpty()) {
                item(key = "empty_pdf") {
                    BengaliEmptyState(
                        icon = Icons.Outlined.PictureAsPdf,
                        title = "এখানে কোনো রিসোর্স পাওয়া যায়নি",
                        subtitle = "অ্যাডমিন প্যানেল বা ফোল্ডার ও ভল্ট থেকে প্রশ্নপত্র/PDF আপলোড করলে এখান থেকে ডাউনলোড, প্রিন্ট ও বুকমার্ক করা যাবে।"
                    )
                }
            } else {
                items(filteredFiles, key = { it.id }) { vf ->
                    val linkedPool = questionsByVault[vf.id].orEmpty()
                    val isBookmarked = vf.id in bookmarkedPdfIds
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isBookmarked) ChampagneGold.copy(alpha = 0.7f)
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BurgundyRoyal.copy(alpha = 0.12f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = BurgundyRoyal)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = vf.title.ifBlank { vf.fileName },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${Subject.fromRaw(vf.subject).labelBn} • ${vf.fileType} • প্রশ্ন: ${linkedPool.size.takeIf { it > 0 } ?: vf.questionCount.toInt()}টি",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleBookmark(vf.id) },
                                    modifier = Modifier.testTag("pdf_bookmark_${vf.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = if (isBookmarked) "বুকমার্ক সরান" else "বুকমার্ক করুন",
                                        tint = if (isBookmarked) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        QuestionSheetPdfExporter.exportAndSharePdf(
                                            context = context,
                                            title = vf.title.ifBlank { vf.fileName },
                                            questions = linkedPool
                                        ).onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                err.localizedMessage ?: "PDF তৈরি হয়নি",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    enabled = linkedPool.isNotEmpty(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PDF শেয়ার", maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        onPracticeFile(vf.title.ifBlank { vf.fileName }, linkedPool)
                                    },
                                    enabled = linkedPool.isNotEmpty(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("প্র্যাকটিস", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
