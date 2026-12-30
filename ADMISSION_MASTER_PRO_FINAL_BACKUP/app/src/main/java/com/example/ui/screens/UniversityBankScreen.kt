package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.QuestionBankClassifier
import com.example.data.local.QuestionOrigin
import com.example.data.local.UniversityGroup
import com.example.data.model.Question
import com.example.data.model.Subject
import com.example.data.model.VaultFile
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.RichQuestionText
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold

private data class ClassifiedQuestion(
    val question: Question,
    val university: UniversityGroup?,
    val year: String?,
    val unit: String?,
    val origin: QuestionOrigin
)

@Composable
fun UniversityBankScreen(
    questions: List<Question>,
    vaultFiles: List<VaultFile>,
    onStartPractice: (title: String, pool: List<Question>, isExam: Boolean) -> Unit,
    onAskAiExplain: (Question) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val vaultMap = remember(vaultFiles) { vaultFiles.associateBy { it.id } }
    val classified = remember(questions, vaultMap) {
        questions.map { q ->
            ClassifiedQuestion(
                question = q,
                university = QuestionBankClassifier.detectUniversity(q, vaultMap),
                year = QuestionBankClassifier.extractYear(q, vaultMap),
                unit = QuestionBankClassifier.extractUnit(q, vaultMap),
                origin = QuestionBankClassifier.classifyOrigin(q, vaultMap)
            )
        }
    }

    var selectedOrigin by remember { mutableStateOf(QuestionOrigin.PREVIOUS_YEAR) }
    var selectedUniversity by remember { mutableStateOf<UniversityGroup?>(null) }
    var selectedYear by remember { mutableStateOf("ALL") }
    var selectedUnit by remember { mutableStateOf("ALL") }
    var selectedSubject by remember { mutableStateOf("ALL") }
    var topicQuery by remember { mutableStateOf("") }

    val originScoped = remember(classified, selectedOrigin) {
        classified.filter { it.origin == selectedOrigin }
    }

    val availableYears = remember(originScoped, selectedUniversity) {
        originScoped
            .filter { selectedUniversity == null || it.university == selectedUniversity }
            .mapNotNull { it.year }
            .distinct()
            .sortedDescending()
    }

    val availableUnits = remember(originScoped, selectedUniversity) {
        originScoped
            .filter { selectedUniversity == null || it.university == selectedUniversity }
            .mapNotNull { it.unit }
            .distinct()
            .sorted()
    }

    val filtered = remember(originScoped, selectedUniversity, selectedYear, selectedUnit, selectedSubject, topicQuery) {
        val qLower = topicQuery.trim().lowercase()
        originScoped.filter { item ->
            (selectedUniversity == null || item.university == selectedUniversity) &&
                (selectedYear == "ALL" || item.year == selectedYear) &&
                (selectedUnit == "ALL" || item.unit == selectedUnit) &&
                (selectedSubject == "ALL" || item.question.subject.equals(selectedSubject, ignoreCase = true)) &&
                (qLower.isBlank() ||
                    item.question.text.lowercase().contains(qLower) ||
                    item.question.topic.lowercase().contains(qLower) ||
                    item.question.source.lowercase().contains(qLower))
        }
    }

    val origins = QuestionOrigin.entries
    val originCounts = remember(classified) {
        origins.associateWith { orig -> classified.count { it.origin == orig } }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("univ_bank_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "বিশ্ববিদ্যালয় প্রশ্নব্যাংক",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "যাচাইকৃত বিগত বছর • অ্যাডমিন • মডেল টেস্ট • AI আলাদা",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                ScrollableTabRow(
                    selectedTabIndex = origins.indexOf(selectedOrigin),
                    edgePadding = 12.dp
                ) {
                    origins.forEach { origin ->
                        Tab(
                            selected = selectedOrigin == origin,
                            onClick = {
                                selectedOrigin = origin
                                selectedYear = "ALL"
                                selectedUnit = "ALL"
                            },
                            text = {
                                Text(
                                    text = "${origin.labelBn} (${originCounts[origin] ?: 0})",
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("origin_tab_${origin.name.lowercase()}")
                        )
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (selectedOrigin == QuestionOrigin.AI_PRACTICE) {
                item(key = "ai_warning_banner") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BurgundyRoyal.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, BurgundyRoyal.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = BurgundyRoyal, modifier = Modifier.size(18.dp))
                            Text(
                                text = "এগুলো AI তৈরি অনুশীলন প্রশ্ন — অফিশিয়াল বিগত বছরের বিশ্ববিদ্যালয় প্রশ্ন নয়।",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item(key = "filters_block") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = topicQuery,
                        onValueChange = { topicQuery = it },
                        placeholder = { Text("টপিক, উৎস বা প্রশ্ন লিখুন...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "বিশ্ববিদ্যালয়",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        FilterChip(
                            selected = selectedUniversity == null,
                            onClick = {
                                selectedUniversity = null
                                selectedYear = "ALL"
                                selectedUnit = "ALL"
                            },
                            label = { Text("সব (${originScoped.size})") },
                            modifier = Modifier.height(48.dp)
                        )
                        UniversityGroup.entries.forEach { univ ->
                            val cnt = originScoped.count { it.university == univ }
                            FilterChip(
                                selected = selectedUniversity == univ,
                                onClick = {
                                    selectedUniversity = univ
                                    selectedYear = "ALL"
                                    selectedUnit = "ALL"
                                },
                                label = { Text("${univ.code} ($cnt)") },
                                modifier = Modifier.height(48.dp).testTag("univ_chip_${univ.code.lowercase()}")
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(
                            "ALL" to "সব বিষয়",
                            "BANGLA" to "বাংলা",
                            "ENGLISH" to "English",
                            "GK" to "সাধারণ জ্ঞান"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = selectedSubject == key,
                                onClick = { selectedSubject = key },
                                label = { Text(label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    if (availableYears.isNotEmpty() || availableUnits.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Icon(
                                Icons.Outlined.FilterList,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterVertically).size(18.dp)
                            )
                            if (availableYears.isNotEmpty()) {
                                FilterChip(
                                    selected = selectedYear == "ALL",
                                    onClick = { selectedYear = "ALL" },
                                    label = { Text("সব সাল") },
                                    modifier = Modifier.height(48.dp)
                                )
                                availableYears.forEach { yr ->
                                    FilterChip(
                                        selected = selectedYear == yr,
                                        onClick = { selectedYear = yr },
                                        label = { Text(yr) },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                            if (availableUnits.isNotEmpty()) {
                                FilterChip(
                                    selected = selectedUnit == "ALL",
                                    onClick = { selectedUnit = "ALL" },
                                    label = { Text("সব ইউনিট") },
                                    modifier = Modifier.height(48.dp)
                                )
                                availableUnits.forEach { u ->
                                    FilterChip(
                                        selected = selectedUnit == u,
                                        onClick = { selectedUnit = u },
                                        label = { Text("ইউনিট $u") },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (filtered.isNotEmpty()) {
                        val pool = filtered.map { it.question }
                        val labelTitle = buildString {
                            append(selectedUniversity?.code ?: "সব বিশ্ববিদ্যালয়")
                            append(" • ")
                            append(selectedOrigin.labelBn)
                            if (selectedYear != "ALL") append(" • $selectedYear")
                            if (selectedUnit != "ALL") append(" • ইউনিট $selectedUnit")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onStartPractice(labelTitle, pool.take(60), false) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("univ_bank_practice_btn")
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("প্র্যাকটিস (${pool.size})", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onStartPractice("$labelTitle (পরীক্ষা)", pool.take(60), true) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("univ_bank_exam_btn")
                            ) {
                                Text("OMR পরীক্ষা", maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty_bank") {
                    BengaliEmptyState(
                        icon = Icons.Outlined.AccountBalance,
                        title = "এই ফিল্টারে কোনো প্রশ্ন পাওয়া যায়নি",
                        subtitle = "অ্যাপ কখনো কাল্পনিক বিশ্ববিদ্যালয় বা বিগত বছরের প্রশ্ন তৈরি করে না। ফোল্ডার ও ভল্ট থেকে আসল প্রশ্নব্যাংক আপলোড করলে এখানে স্বয়ংক্রিয়ভাবে শ্রেণিবদ্ধ হয়ে দেখাবে।"
                    )
                }
            } else {
                items(filtered.take(120), key = { it.question.id }) { item ->
                    val q = item.question
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (item.origin == QuestionOrigin.PREVIOUS_YEAR) {
                                    Icon(Icons.Outlined.Verified, contentDescription = "যাচাইকৃত", tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                }
                                val meta = listOfNotNull(
                                    item.university?.code,
                                    item.year,
                                    item.unit?.let { "ইউনিট $it" },
                                    Subject.fromRaw(q.subject).labelBn
                                ).joinToString(" • ")
                                Text(
                                    text = meta.ifBlank { item.origin.labelBn },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            RichQuestionText(
                                text = q.extractedParts().stem,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (q.source.isNotBlank()) {
                                Text(
                                    text = "উৎস: ${q.source}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onAskAiExplain(q) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("AI ব্যাখ্যা", maxLines = 1)
                                }
                                Button(
                                    onClick = { onStartPractice(q.topic.ifBlank { "একক অনুশীলন" }, listOf(q), false) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("অনুশীলন", maxLines = 1)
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
