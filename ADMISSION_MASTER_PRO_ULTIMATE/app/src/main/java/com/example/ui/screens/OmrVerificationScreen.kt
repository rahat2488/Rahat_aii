package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppConstants
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch

/** Converts Bengali ('০'..'৯') or any Unicode digits into clean ASCII '0'..'9'. */
internal fun normalizeDigitsToAscii(raw: String): String = buildString(raw.length) {
    for (ch in raw) {
        when {
            ch in '0'..'9' -> append(ch)
            ch in '\u09E6'..'\u09EF' -> append(('0'.code + (ch - '\u09E6')).toChar())
            ch.isDigit() -> append(('0'.code + ch.digitToInt()).toChar())
        }
    }
}

@Composable
fun OmrVerificationScreen(
    examTitle: String,
    questionCount: Int,
    totalMarks: Double,
    durationMinutes: Int,
    studentName: String,
    expectedRoll: String,
    expectedReg: String,
    onVerifiedStart: () -> Unit,
    onClose: () -> Unit,
    onUpdateRollReg: ((newRoll: String, newReg: String) -> Unit)? = null,
    subjectLabel: String = "",
    positiveMark: Double = 1.0,
    negativeMark: Double = 0.25
) {
    BackHandler { onClose() }

    val targetRoll = remember(expectedRoll) { normalizeDigitsToAscii(expectedRoll) }
    val targetReg = remember(expectedReg) { normalizeDigitsToAscii(expectedReg) }

    var filledRoll by remember(targetRoll) { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var filledReg by remember(targetReg) { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var showEditNumberDialog by remember { mutableStateOf(false) }

    val rollMatches = targetRoll.indices.count { i ->
        filledRoll[i] == targetRoll[i].digitToInt()
    }
    val regMatches = targetReg.indices.count { i ->
        filledReg[i] == targetReg[i].digitToInt()
    }
    val isRollValid = targetRoll.isNotEmpty() && rollMatches == targetRoll.length
    val isRegValid = targetReg.isNotEmpty() && regMatches == targetReg.length
    val isAllVerified = isRollValid && isRegValid

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val matchGreen = if (isDark) EmeraldBright else EmeraldDeep
    val errorRed = MaterialTheme.colorScheme.error

    val marksText = if (totalMarks % 1.0 == 0.0) "${totalMarks.toInt()}" else "%.1f".format(totalMarks)

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("omr_gate_back_btn")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ফিরে যান")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OMR রোল ও রেজিস্ট্রেশন যাচাই",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = examTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Exam & Student Summary Banner
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = AppConstants.APP_NAME,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (onUpdateRollReg != null) {
                                TextButton(
                                    onClick = { showEditNumberDialog = true },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("omr_edit_numbers_btn")
                                ) {
                                    Icon(
                                        Icons.Outlined.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("রোল/রেজি. এডিট", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Text(
                            text = examTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val scheme = com.example.exam.ExamMarkingScheme.fromRaw(positiveMark, negativeMark)
                        Text(
                            text = "$questionCount টি প্রশ্ন • মোট মার্ক: $marksText • সময়: $durationMinutes মিনিট",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (subjectLabel.isNotBlank()) {
                            Text(
                                text = "বিষয় / বিভাগ: $subjectLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "মার্কিং নিয়ম: ${scheme.summaryLabelBn()} (সঠিক +${com.example.exam.ExamScoringEngine.formatMark(scheme.safePositive)}, ভুল −${com.example.exam.ExamScoringEngine.formatMark(scheme.safeNegative)}, দাগাননি 0)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "পরীক্ষার্থী: ${studentName.ifBlank { "শিক্ষার্থী" }}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "রোল (${targetRoll.length} ঘর): $targetRoll\nরেজি. (${targetReg.length} ঘর): $targetReg",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "পরীক্ষা শুরু করতে রোল ও রেজিস্ট্রেশনের প্রতিটি ঘরের নিচে সঠিক OMR বৃত্ত (0–9) ভরাট করুন। পরীক্ষার সময় Submit করার আগে উত্তর পরিবর্তন করা যাবে, সময় শেষ হলে Auto Submit হবে।",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Roll Number OMR Grid
                OmrDigitMatrixCard(
                    title = "HSC রোল নম্বর (OMR)",
                    icon = Icons.Outlined.Badge,
                    targetDigits = targetRoll,
                    filledMap = filledRoll,
                    matchedCount = rollMatches,
                    isCompleteMatch = isRollValid,
                    matchGreen = matchGreen,
                    errorRed = errorRed,
                    onBubbleTap = { col, digit ->
                        filledRoll = filledRoll + (col to digit)
                    },
                    onClear = { filledRoll = emptyMap() },
                    testTagPrefix = "omr_roll"
                )

                // Registration Number OMR Grid
                OmrDigitMatrixCard(
                    title = "HSC রেজিস্ট্রেশন নম্বর (OMR)",
                    icon = Icons.Outlined.Numbers,
                    targetDigits = targetReg,
                    filledMap = filledReg,
                    matchedCount = regMatches,
                    isCompleteMatch = isRegValid,
                    matchGreen = matchGreen,
                    errorRed = errorRed,
                    onBubbleTap = { col, digit ->
                        filledReg = filledReg + (col to digit)
                    },
                    onClear = { filledReg = emptyMap() },
                    testTagPrefix = "omr_reg"
                )

                Spacer(Modifier.height(8.dp))
            }

            // Bottom Start Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "রোল: $rollMatches/${targetRoll.length}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = if (isRollValid) matchGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "রেজিস্ট্রেশন: $regMatches/${targetReg.length}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = if (isRegValid) matchGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isAllVerified) "✓ যাচাই সম্পন্ন" else "OMR মেলান",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isAllVerified) matchGreen else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = onVerifiedStart,
                        enabled = isAllVerified,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = matchGreen,
                            contentColor = if (isDark) Color(0xFF00261E) else Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("omr_gate_start_exam_btn")
                    ) {
                        Icon(
                            if (isAllVerified) Icons.Outlined.PlayArrow else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isAllVerified) {
                                "পরীক্ষা শুরু করুন ($questionCount টি MCQ • $marksText মার্ক)"
                            } else {
                                "রোল ও রেজিস্ট্রেশন OMR মিলিয়ে ভরাট করুন"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showEditNumberDialog && onUpdateRollReg != null) {
        EditOmrNumbersDialog(
            initialRoll = targetRoll,
            initialReg = targetReg,
            onDismiss = { showEditNumberDialog = false },
            onSave = { newRoll, newReg ->
                onUpdateRollReg(newRoll, newReg)
                showEditNumberDialog = false
            }
        )
    }
}

@Composable
private fun EditOmrNumbersDialog(
    initialRoll: String,
    initialReg: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var roll by remember(initialRoll) { mutableStateOf(initialRoll) }
    var reg by remember(initialReg) { mutableStateOf(initialReg) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("রোল ও রেজিস্ট্রেশন নম্বর আপডেট", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "যত সংখ্যার রোল বা রেজিস্ট্রেশন (যেমন ১১ ডিজিট) দেবেন, OMR ছকেও ঠিক ততটি ঘর স্বয়ংক্রিয়ভাবে তৈরি হবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = roll,
                    onValueChange = {
                        roll = normalizeDigitsToAscii(it).take(12)
                        errorMsg = null
                    },
                    label = { Text("HSC রোল নম্বর (${roll.length} ডিজিট)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("omr_dialog_roll_input")
                )
                OutlinedTextField(
                    value = reg,
                    onValueChange = {
                        reg = normalizeDigitsToAscii(it).take(15)
                        errorMsg = null
                    },
                    label = { Text("HSC রেজিস্ট্রেশন নম্বর (${reg.length} ডিজিট)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("omr_dialog_reg_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        roll.length < 4 -> errorMsg = "সঠিক HSC রোল নম্বর লিখুন (কমপক্ষে ৪ ডিজিট)।"
                        reg.length < 4 -> errorMsg = "সঠিক HSC রেজিস্ট্রেশন নম্বর লিখুন (কমপক্ষে ৪ ডিজিট)।"
                        else -> onSave(roll, reg)
                    }
                },
                modifier = Modifier.testTag("omr_dialog_save_btn")
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
private fun OmrDigitMatrixCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    targetDigits: String,
    filledMap: Map<Int, Int>,
    matchedCount: Int,
    isCompleteMatch: Boolean,
    matchGreen: Color,
    errorRed: Color,
    onBubbleTap: (columnIndex: Int, digit: Int) -> Unit,
    onClear: () -> Unit,
    testTagPrefix: String
) {
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val columnWidthDp = 48.dp
    val columnGapDp = 6.dp
    val stepPx = remember(density) { with(density) { (columnWidthDp + columnGapDp).toPx() } }

    var activeColumn by remember(targetDigits) { mutableIntStateOf(0) }

    fun scrollToColumn(col: Int) {
        val clamped = col.coerceIn(0, (targetDigits.length - 1).coerceAtLeast(0))
        activeColumn = clamped
        val targetPx = (clamped * stepPx - stepPx).toInt().coerceIn(0, scrollState.maxValue)
        scope.launch {
            scrollState.animateScrollTo(targetPx)
        }
    }

    LaunchedEffect(filledMap.isEmpty(), targetDigits) {
        if (filledMap.isEmpty() && targetDigits.isNotEmpty()) {
            activeColumn = 0
            scrollState.animateScrollTo(0)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (isCompleteMatch) 1.5.dp else 1.dp,
            color = if (isCompleteMatch) matchGreen else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isCompleteMatch) matchGreen else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "মোট ${targetDigits.length}টি ঘর • মিলেছে: $matchedCount/${targetDigits.length}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCompleteMatch) matchGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = onClear,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("${testTagPrefix}_clear_btn")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("মুছুন")
                }
            }

            if (targetDigits.isEmpty()) {
                Text(
                    text = "প্রোফাইলে রোল/রেজিস্ট্রেশন নম্বর সংরক্ষিত নেই। অনুগ্রহ করে সেটিংস থেকে তথ্য যুক্ত করুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = errorRed
                )
            } else {
                // Full-width overview strip showing ALL digit boxes (1..N) at once with zero horizontal cutoff
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        targetDigits.forEachIndexed { colIdx, expectedChar ->
                            val expectedDigit = expectedChar.digitToInt()
                            val selectedDigit = filledMap[colIdx]
                            val isColMatch = selectedDigit == expectedDigit
                            val isColWrong = selectedDigit != null && !isColMatch
                            val isActive = colIdx == activeColumn

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { scrollToColumn(colIdx) }
                                    .testTag("${testTagPrefix}_overview_${colIdx}")
                            ) {
                                Text(
                                    text = "${colIdx + 1}",
                                    fontSize = 9.sp,
                                    fontFamily = MonoFontFamily,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            when {
                                                isColMatch -> matchGreen.copy(alpha = 0.22f)
                                                isColWrong -> errorRed.copy(alpha = 0.22f)
                                                isActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            }
                                        )
                                        .border(
                                            width = if (isActive) 1.5.dp else 1.dp,
                                            color = when {
                                                isColMatch -> matchGreen
                                                isColWrong -> errorRed
                                                isActive -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                ) {
                                    Text(
                                        text = selectedDigit?.toString() ?: "·",
                                        fontSize = if (targetDigits.length >= 11) 12.sp else 14.sp,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isColMatch -> matchGreen
                                            isColWrong -> errorRed
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Show explicit scroll controls & progress bar whenever columns exceed viewport width
                    if (scrollState.maxValue > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        scrollState.animateScrollTo(
                                            (scrollState.value - (stepPx * 2).toInt()).coerceAtLeast(0)
                                        )
                                    }
                                },
                                enabled = scrollState.value > 0,
                                modifier = Modifier.testTag("${testTagPrefix}_scroll_left_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                    contentDescription = "বামে যান"
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "সব ${targetDigits.length}টি ঘর দেখতে বামে-ডানে স্ক্রল করুন",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(4.dp))
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                ) {
                                    val thumbFraction = (maxWidth / (maxWidth + with(density) { scrollState.maxValue.toDp() }))
                                        .coerceIn(0.22f, 0.9f)
                                    val thumbWidth = maxWidth * thumbFraction
                                    val progress = (scrollState.value.toFloat() / scrollState.maxValue.toFloat())
                                        .coerceIn(0f, 1f)
                                    val thumbOffset = (maxWidth - thumbWidth) * progress
                                    Box(
                                        modifier = Modifier
                                            .offset(x = thumbOffset)
                                            .width(thumbWidth)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    scope.launch {
                                        scrollState.animateScrollTo(
                                            (scrollState.value + (stepPx * 2).toInt()).coerceAtMost(scrollState.maxValue)
                                        )
                                    }
                                },
                                enabled = scrollState.value < scrollState.maxValue,
                                modifier = Modifier.testTag("${testTagPrefix}_scroll_right_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = "ডানে যান"
                                )
                            }
                        }
                    }
                }

                // Horizontally scrollable full-size 0–9 OMR bubble matrix (48dp touch targets)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(columnGapDp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState)
                ) {
                    targetDigits.forEachIndexed { colIdx, expectedChar ->
                        val expectedDigit = expectedChar.digitToInt()
                        val selectedDigit = filledMap[colIdx]
                        val isColMatch = selectedDigit == expectedDigit
                        val isColWrong = selectedDigit != null && !isColMatch
                        val isActive = colIdx == activeColumn

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .width(columnWidthDp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                                    else Color.Transparent
                                )
                                .padding(vertical = 4.dp)
                        ) {
                            // Column number badge (1..N)
                            Text(
                                text = "ঘর ${colIdx + 1}",
                                fontSize = 10.sp,
                                fontFamily = MonoFontFamily,
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )

                            // Selected digit box at top of column
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(width = 40.dp, height = 34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isColMatch -> matchGreen.copy(alpha = 0.18f)
                                            isColWrong -> errorRed.copy(alpha = 0.18f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    )
                                    .border(
                                        width = if (isActive) 1.5.dp else 1.dp,
                                        color = when {
                                            isColMatch -> matchGreen
                                            isColWrong -> errorRed
                                            isActive -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = RoundedCornerShape(8.dp)
                                    )
                            ) {
                                Text(
                                    text = selectedDigit?.toString() ?: "—",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isColMatch -> matchGreen
                                        isColWrong -> errorRed
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }

                            // 0–9 clickable bubbles with full 48dp touch targets
                            (0..9).forEach { digit ->
                                val isFilled = selectedDigit == digit
                                val fillColor = when {
                                    isFilled && digit == expectedDigit -> matchGreen
                                    isFilled && digit != expectedDigit -> errorRed
                                    else -> Color.Transparent
                                }
                                val borderColor = when {
                                    isFilled && digit == expectedDigit -> matchGreen
                                    isFilled && digit != expectedDigit -> errorRed
                                    else -> MaterialTheme.colorScheme.outline
                                }
                                val textColor = when {
                                    isFilled -> Color.White
                                    else -> MaterialTheme.colorScheme.onSurface
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onBubbleTap(colIdx, digit)
                                            if (digit == expectedDigit && colIdx < targetDigits.lastIndex) {
                                                scrollToColumn(colIdx + 1)
                                            } else {
                                                activeColumn = colIdx
                                            }
                                        }
                                        .testTag("${testTagPrefix}_${colIdx}_${digit}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(fillColor)
                                            .border(1.5.dp, borderColor, CircleShape)
                                    ) {
                                        Text(
                                            text = digit.toString(),
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = textColor,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
