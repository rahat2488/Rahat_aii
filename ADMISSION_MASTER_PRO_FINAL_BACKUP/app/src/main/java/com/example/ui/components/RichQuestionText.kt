package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Question
import com.example.data.model.QuestionMarkup
import com.example.ui.theme.MonoFontFamily

/**
 * Parses inline question markup (`<u>...</u>`, `[u]...[/u]`, `<ins>...</ins>`, `__word__`,
 * `<b>...</b>`, `<i>...</i>`) into a Compose [AnnotatedString] with real visual underlines.
 * Fill-in-the-blank underscores like `_____` (3+ consecutive underscores) and all punctuation
 * (commas, semicolons, colons, dashes, quotes, দাঁড়ি) are preserved verbatim.
 */
fun parseRichQuestionAnnotatedString(
    raw: String,
    underlineColor: Color = Color.Unspecified
): AnnotatedString {
    val normalized = QuestionMarkup.normalizeInlineMarkup(raw)
    if (normalized.isEmpty()) return AnnotatedString("")

    val tokenRegex = Regex("""<(/?)([ubi])>""", RegexOption.IGNORE_CASE)
    return buildAnnotatedString {
        var cursor = 0
        var uDepth = 0
        var bDepth = 0
        var iDepth = 0

        fun activeStyle(): SpanStyle? {
            if (uDepth <= 0 && bDepth <= 0 && iDepth <= 0) return null
            return SpanStyle(
                textDecoration = if (uDepth > 0) TextDecoration.Underline else TextDecoration.None,
                fontWeight = if (bDepth > 0) FontWeight.Bold else if (uDepth > 0) FontWeight.SemiBold else null,
                fontStyle = if (iDepth > 0) FontStyle.Italic else null,
                color = if (uDepth > 0 && underlineColor != Color.Unspecified) underlineColor else Color.Unspecified
            )
        }

        fun appendStyled(chunk: String) {
            if (chunk.isEmpty()) return
            val style = activeStyle()
            if (style != null) {
                pushStyle(style)
                append(chunk)
                pop()
            } else {
                append(chunk)
            }
        }

        for (match in tokenRegex.findAll(normalized)) {
            if (match.range.first > cursor) {
                appendStyled(normalized.substring(cursor, match.range.first))
            }
            val isClosing = match.groupValues[1] == "/"
            when (match.groupValues[2].lowercase()) {
                "u" -> uDepth = if (isClosing) (uDepth - 1).coerceAtLeast(0) else uDepth + 1
                "b" -> bDepth = if (isClosing) (bDepth - 1).coerceAtLeast(0) else bDepth + 1
                "i" -> iDepth = if (isClosing) (iDepth - 1).coerceAtLeast(0) else iDepth + 1
            }
            cursor = match.range.last + 1
        }
        if (cursor < normalized.length) {
            appendStyled(normalized.substring(cursor))
        }
    }
}

@Composable
fun RichQuestionText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    underlineColor: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val annotated = remember(text, underlineColor) {
        parseRichQuestionAnnotatedString(text, underlineColor = underlineColor)
    }
    Text(
        text = annotated,
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier
    )
}

@Composable
fun PassageCard(
    passageTitle: String,
    passage: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = true,
    compactLabel: String? = null
) {
    if (passage.isBlank()) return
    var expanded by remember(passage, initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    val heading = passageTitle.ifBlank {
        if (passage.any { it in '\u0980'..'\u09FF' }) "উদ্দীপক / প্যাসেজ" else "Reading Passage"
    }

    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.28f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = compactLabel ?: heading,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    if (!expanded) {
                        Text(
                            text = "সম্পূর্ণ পড়তে ট্যাপ করুন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "প্যাসেজ লুকান" else "প্যাসেজ দেখুন",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (compactLabel != null && heading.isNotBlank()) {
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    RichQuestionText(
                        text = passage,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.18f
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        underlineColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun SubjectSectionHeader(
    sectionTitleBn: String,
    count: Int,
    sectionNumber: Int,
    totalSections: Int,
    modifier: Modifier = Modifier,
    subtitleOverride: String? = null
) {
    val accent = when (QuestionMarkup.canonicalSectionKey(sectionTitleBn, sectionTitleBn)) {
        "BANGLA" -> MaterialTheme.colorScheme.secondary
        "ENGLISH" -> MaterialTheme.colorScheme.primary
        "ANALYTICAL" -> Color(0xFF7C3AED)
        "MATH" -> Color(0xFF0284C7)
        "ECONOMICS" -> Color(0xFF0D9488)
        "GK" -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sectionTitleBn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = subtitleOverride ?: ("ক্রম: ১ থেকে $count পর্যন্ত" +
                        if (totalSections > 1) " • অংশ $sectionNumber/$totalSections" else ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = accent,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "${count}টি",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

data class SectionGroupSummary(
    val sectionIndex: Int,
    val key: String,
    val titleBn: String,
    val count: Int,
    val firstQuestionIndex: Int,
    val isElective: Boolean = false
)

data class SectionedQuestionEntry(
    val globalIndex: Int,
    val question: Question,
    val sectionIndex: Int,
    val sectionKey: String,
    val sectionTitleBn: String,
    val sectionCount: Int,
    val numberInSection: Int,
    val isFirstInSection: Boolean,
    val passageTitle: String,
    val passage: String,
    val passagePosition: String,
    val stem: String,
    val isFirstOfPassage: Boolean
)

data class SectionedPaperLayout(
    val entries: List<SectionedQuestionEntry>,
    val sections: List<SectionGroupSummary>,
    val hasMultipleSections: Boolean,
    val hasDUnitElectives: Boolean = false,
    val electiveSections: List<SectionGroupSummary> = emptyList()
)

/**
 * Groups contiguous questions by subject/section (preserving uploaded PDF sequence),
 * supports extensible subjects (Unit B: বাংলা/ইংরেজি/GK; Unit D: বাংলা/ইংরেজি/বিশ্লেষণ দক্ষতা +
 * elective GK/গণিত/অর্থনীতি; plus any custom section), resets display numbering to `1..N`
 * inside each section, and tracks passage placement (`before` / `after`).
 */
fun computeSectionedPaperLayout(
    questions: List<Question>,
    preserveExplicitSectionNum: Boolean = true
): SectionedPaperLayout {
    if (questions.isEmpty()) {
        return SectionedPaperLayout(emptyList(), emptyList(), false)
    }

    data class Run(
        val key: String,
        val titleBn: String,
        val indices: MutableList<Int>,
        var markedElective: Boolean = false
    )
    val runs = mutableListOf<Run>()
    for (i in questions.indices) {
        val q = questions[i]
        val rawSec = q.sectionTag().orEmpty().ifBlank { q.subject }
        val key = QuestionMarkup.canonicalSectionKey(rawSec, q.subject)
        val titleBn = QuestionMarkup.sectionDisplayTitleBn(rawSec.ifBlank { q.subject })
        val isElecTag = q.isElectiveTagged()
        if (runs.isEmpty() || runs.last().key != key) {
            runs.add(Run(key = key, titleBn = titleBn, indices = mutableListOf(i), markedElective = isElecTag))
        } else {
            runs.last().indices.add(i)
            if (isElecTag) runs.last().markedElective = true
        }
    }

    val uniqueKeys = runs.map { it.key }.toSet()
    val looksLikeDUnit = ("ANALYTICAL" in uniqueKeys) &&
        uniqueKeys.count { QuestionMarkup.isDUnitElectiveKey(it) } >= 2
    val hasExplicitElectives = runs.count { it.markedElective } >= 2

    val sections = runs.mapIndexed { sIdx, run ->
        val isElec = run.markedElective || (looksLikeDUnit && QuestionMarkup.isDUnitElectiveKey(run.key))
        SectionGroupSummary(
            sectionIndex = sIdx,
            key = run.key,
            titleBn = run.titleBn,
            count = run.indices.size,
            firstQuestionIndex = run.indices.first(),
            isElective = isElec
        )
    }

    val electiveSections = sections.filter { it.isElective }
    val entries = mutableListOf<SectionedQuestionEntry>()
    var prevPassageSig = ""

    runs.forEachIndexed { sIdx, run ->
        run.indices.forEachIndexed { localIdx, qIdx ->
            val q = questions[qIdx]
            val parts = QuestionMarkup.extractFromQuestionFields(q.text, q.explanation)
            val resolvedPos = q.passagePositionTag() ?: parts.passagePosition
            val displayNum = if (preserveExplicitSectionNum) {
                q.explicitSectionNumber()?.takeIf { it > 0 } ?: (localIdx + 1)
            } else {
                localIdx + 1
            }
            val passageSig = if (parts.passage.isNotBlank()) {
                val pgrp = q.passageGroupTag().orEmpty()
                if (pgrp.isNotBlank()) "${run.key}|$pgrp|${parts.passage.take(80)}"
                else "${run.key}|${parts.passage}"
            } else ""
            val isFirstOfPassage = parts.passage.isNotBlank() && passageSig != prevPassageSig
            prevPassageSig = passageSig

            entries.add(
                SectionedQuestionEntry(
                    globalIndex = qIdx,
                    question = q,
                    sectionIndex = sIdx,
                    sectionKey = run.key,
                    sectionTitleBn = run.titleBn,
                    sectionCount = run.indices.size,
                    numberInSection = displayNum,
                    isFirstInSection = localIdx == 0,
                    passageTitle = parts.passageTitle,
                    passage = parts.passage,
                    passagePosition = resolvedPos,
                    stem = parts.stem,
                    isFirstOfPassage = isFirstOfPassage
                )
            )
        }
    }

    return SectionedPaperLayout(
        entries = entries,
        sections = sections,
        hasMultipleSections = sections.size > 1,
        hasDUnitElectives = hasExplicitElectives || looksLikeDUnit,
        electiveSections = electiveSections
    )
}
