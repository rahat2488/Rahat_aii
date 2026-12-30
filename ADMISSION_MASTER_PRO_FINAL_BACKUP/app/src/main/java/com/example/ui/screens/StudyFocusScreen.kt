package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppStudyConfig
import com.example.data.local.FocusTimerSchedule
import com.example.widget.StudyProgressWidgetProvider
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

@Composable
fun StudyFocusScreen(
    config: AppStudyConfig,
    onSetDailyTargetHours: (Int) -> Unit,
    onLogFocusMinutes: (minutes: Int, subjectKey: String) -> Unit,
    onSaveNightRevision: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit,
    initialSchedule: FocusTimerSchedule = FocusTimerSchedule(),
    onSaveSchedule: (FocusTimerSchedule) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var schedule by remember(initialSchedule) { mutableStateOf(initialSchedule) }
    var isBreakPhase by remember { mutableStateOf(false) }
    var selectedModeMinutes by remember(initialSchedule.focusMinutes) { mutableIntStateOf(initialSchedule.focusMinutes) }
    var selectedSubject by remember(initialSchedule.subjectKey) { mutableStateOf(initialSchedule.subjectKey) }
    var remainingSeconds by remember(initialSchedule.focusMinutes) { mutableIntStateOf(initialSchedule.focusMinutes * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var focusLockMode by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var ambientBreath by remember { mutableStateOf(true) }

    fun updateAndPersistSchedule(newSched: FocusTimerSchedule) {
        schedule = newSched
        onSaveSchedule(newSched)
    }

    BackHandler {
        when {
            focusLockMode && isRunning -> showExitConfirm = true
            focusLockMode -> focusLockMode = false
            else -> onBack()
        }
    }

    LaunchedEffect(isRunning, selectedModeMinutes, selectedSubject, isBreakPhase, schedule.breakMinutes, schedule.autoStartBreak) {
        if (!isRunning) return@LaunchedEffect
        var secondsElapsed = 0
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
            secondsElapsed++
            if (!isBreakPhase && secondsElapsed >= 60) {
                secondsElapsed = 0
                onLogFocusMinutes(1, selectedSubject)
            }
        }
        if (remainingSeconds == 0 && isRunning) {
            if (!isBreakPhase) {
                if (secondsElapsed >= 20) onLogFocusMinutes(1, selectedSubject)
                if (schedule.autoStartBreak) {
                    isBreakPhase = true
                    remainingSeconds = schedule.breakMinutes.coerceIn(1, 60) * 60
                    onToast("অসাধারণ! এখন ${schedule.breakMinutes} মিনিটের বিরতি শুরু হলো।")
                } else {
                    isRunning = false
                    onToast("অসাধারণ! ফোকাস সেশন সম্পন্ন হয়েছে।")
                }
            } else {
                isBreakPhase = false
                isRunning = false
                remainingSeconds = selectedModeMinutes * 60
                onToast("বিরতি শেষ! পরের ফোকাস সেশনের জন্য প্রস্তুত।")
            }
        }
    }

    val totalTargetMinutes = config.dailyFocusTargetHours.coerceIn(1, 16) * 60
    val dailyFraction = (config.focusMinutesToday.toFloat() / totalTargetMinutes).coerceIn(0f, 1f)
    val doneHoursLabel = String.format(Locale.US, "%.1f", config.focusMinutesToday / 60.0)
    val sessionFraction = 1f - (remainingSeconds.toFloat() / (selectedModeMinutes * 60).coerceAtLeast(1))
    val timerDisplay = String.format(Locale.US, "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60)

    val subjectBreakdown = remember(config.focusSubjectMinutesJson) {
        val obj = runCatching { JSONObject(config.focusSubjectMinutesJson) }.getOrDefault(JSONObject())
        listOf(
            "BANGLA" to ("বাংলা" to obj.optInt("BANGLA", 0)),
            "ENGLISH" to ("English" to obj.optInt("ENGLISH", 0)),
            "GK" to ("সাধারণ জ্ঞান" to obj.optInt("GK", 0))
        )
    }

    val weeklyBars = remember(config.focusWeeklyMinutesJson, config.focusMinutesToday) {
        val obj = runCatching { JSONObject(config.focusWeeklyMinutesJson) }.getOrDefault(JSONObject())
        val labels = listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")
        (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = String.format(
                Locale.US,
                "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            val label = labels.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { "দিন" }
            val mins = if (offset == 0) config.focusMinutesToday else obj.optInt(key, 0)
            label to mins
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("ফোকাস লক বন্ধ করবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("চলমান টাইমার থামিয়ে ফোকাস লক থেকে বের হতে চান?") },
            confirmButton = {
                Button(onClick = {
                    showExitConfirm = false
                    focusLockMode = false
                }) { Text("বের হন") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("চালিয়ে যান") }
            }
        )
    }

    if (focusLockMode) {
        val pulse by rememberInfiniteTransition(label = "focusPulse").animateFloat(
            initialValue = 0.25f,
            targetValue = 0.55f,
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
            label = "pulseAlpha"
        )
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF030712), Color(0xFF0B1426), Color(0xFF020617))
                    )
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = when (selectedSubject) {
                            "BANGLA" -> "ডিপ ফোকাস • বাংলা"
                            "GK" -> "ডিপ ফোকাস • সাধারণ জ্ঞান"
                            else -> "ডিপ ফোকাস • English"
                        },
                        color = Color(0xFFE2E8F0),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(250.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 14.dp.toPx()
                        val d = size.minDimension - stroke
                        val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                        if (ambientBreath) {
                            drawCircle(
                                color = Color(0xFF38BDF8).copy(alpha = pulse * 0.22f),
                                radius = (d / 2f) + 12.dp.toPx()
                            )
                        }
                        drawArc(
                            color = Color.White.copy(alpha = 0.12f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(d, d),
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF10B981))),
                            startAngle = -90f,
                            sweepAngle = 360f * sessionFraction.coerceIn(0.01f, 1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(d, d),
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = timerDisplay,
                            color = Color.White,
                            fontSize = 52.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "আজ: $doneHoursLabel / ${config.dailyFocusTargetHours} ঘণ্টা",
                            color = Color(0xFF94A3B8),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { isRunning = !isRunning },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(52.dp).testTag("focus_lock_toggle_btn")
                    ) {
                        Icon(if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRunning) "বিরতি" else "শুরু করুন", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            if (isRunning) showExitConfirm = true else focusLockMode = false
                        },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Outlined.FullscreenExit, null, tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("বাইরে যান", color = Color.White)
                    }
                }

                Text(
                    text = "নীরবতা ও মনোযোগ ধরে রাখো — প্রতিটি মিনিট তোমাকে স্বপ্নের ক্যাম্পাসের কাছাকাছি নিয়ে যাচ্ছে।",
                    color = Color(0xFF94A3B8),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        }
        return
    }

    val ringTrack = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val ringStart = MaterialTheme.colorScheme.primary
    val ringEnd = MaterialTheme.colorScheme.secondary

    Column(modifier = modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("focus_back_btn")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("স্টাডি ফোকাস ও ঘণ্টার লক্ষ্য", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "আজ সম্পন্ন: $doneHoursLabel / ${config.dailyFocusTargetHours} ঘণ্টা (${(dailyFraction * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { focusLockMode = true },
                    modifier = Modifier.testTag("focus_fullscreen_btn")
                ) {
                    Icon(Icons.Outlined.Fullscreen, contentDescription = "ফুলস্ক্রিন ফোকাস লক")
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Custom Daily Target Hours Selector
            item(key = "target_hours_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text("দৈনিক পড়ার ঘণ্টার লক্ষ্য", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("নিজের পছন্দমতো ঘণ্টা সিলেক্ট করুন", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onSetDailyTargetHours((config.dailyFocusTargetHours - 1).coerceAtLeast(1)) },
                                    modifier = Modifier.testTag("target_hour_minus")
                                ) {
                                    Icon(Icons.Outlined.Remove, contentDescription = "ঘণ্টা কমান")
                                }
                                Text(
                                    text = "${config.dailyFocusTargetHours}h",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { onSetDailyTargetHours((config.dailyFocusTargetHours + 1).coerceAtMost(16)) },
                                    modifier = Modifier.testTag("target_hour_plus")
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = "ঘণ্টা বাড়ান")
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf(2, 4, 6, 8, 10, 12).forEach { hrs ->
                                FilterChip(
                                    selected = config.dailyFocusTargetHours == hrs,
                                    onClick = { onSetDailyTargetHours(hrs) },
                                    label = { Text("$hrs ঘণ্টা") },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { dailyFraction },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50))
                        )
                    }
                }
            }

            // Main Timer Hero Card
            item(key = "timer_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        // Complete Custom Duration, Break & Schedule Controls
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "কাস্টম ফোকাস সময়: $selectedModeMinutes মিনিট",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = {
                                            if (!isRunning) {
                                                val v = (selectedModeMinutes - 5).coerceIn(1, 240)
                                                selectedModeMinutes = v
                                                if (!isBreakPhase) remainingSeconds = v * 60
                                                updateAndPersistSchedule(schedule.copy(focusMinutes = v))
                                            }
                                        }) { Icon(Icons.Outlined.Remove, contentDescription = "৫ মিনিট কমান") }
                                        IconButton(onClick = {
                                            if (!isRunning) {
                                                val v = (selectedModeMinutes + 5).coerceIn(1, 240)
                                                selectedModeMinutes = v
                                                if (!isBreakPhase) remainingSeconds = v * 60
                                                updateAndPersistSchedule(schedule.copy(focusMinutes = v))
                                            }
                                        }) { Icon(Icons.Outlined.Add, contentDescription = "৫ মিনিট বাড়ান") }
                                    }
                                }
                                Slider(
                                    value = selectedModeMinutes.toFloat(),
                                    onValueChange = { raw ->
                                        if (!isRunning) {
                                            val v = raw.toInt().coerceIn(1, 240)
                                            selectedModeMinutes = v
                                            if (!isBreakPhase) remainingSeconds = v * 60
                                        }
                                    },
                                    onValueChangeFinished = {
                                        updateAndPersistSchedule(schedule.copy(focusMinutes = selectedModeMinutes))
                                    },
                                    valueRange = 1f..240f
                                )
                                Text(
                                    text = "কাস্টম বিরতি: ${schedule.breakMinutes} মিনিট",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Slider(
                                    value = schedule.breakMinutes.toFloat(),
                                    onValueChange = { raw ->
                                        val v = raw.toInt().coerceIn(1, 60)
                                        schedule = schedule.copy(breakMinutes = v)
                                        if (isBreakPhase && !isRunning) remainingSeconds = v * 60
                                    },
                                    onValueChangeFinished = {
                                        updateAndPersistSchedule(schedule)
                                    },
                                    valueRange = 1f..60f
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "নির্ধারিত সময়: ${schedule.formattedStart()} — ${schedule.formattedEnd()} (${schedule.scheduledTotalMinutes()} মি.)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val nextHour = (schedule.startHour + 1) % 24
                                            updateAndPersistSchedule(schedule.copy(startHour = nextHour))
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("শুরু: ${schedule.formattedStart()}", maxLines = 1) }
                                    OutlinedButton(
                                        onClick = {
                                            val nextHour = (schedule.endHour + 1) % 24
                                            updateAndPersistSchedule(schedule.copy(endHour = nextHour))
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("শেষ: ${schedule.formattedEnd()}", maxLines = 1) }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("ফোকাস শেষে অটো বিরতি শুরু", style = MaterialTheme.typography.labelSmall)
                                    Switch(
                                        checked = schedule.autoStartBreak,
                                        onCheckedChange = { updateAndPersistSchedule(schedule.copy(autoStartBreak = it)) }
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf(15 to "১৫মি.", 25 to "২৫মি.", 45 to "৪৫মি.", 50 to "৫০মি.", 60 to "৬০মি.", 90 to "৯০মি.", 120 to "২ ঘণ্টা").forEach { (mins, label) ->
                                FilterChip(
                                    selected = selectedModeMinutes == mins && !isBreakPhase,
                                    onClick = {
                                        if (!isRunning) {
                                            isBreakPhase = false
                                            selectedModeMinutes = mins
                                            remainingSeconds = mins * 60
                                            updateAndPersistSchedule(schedule.copy(focusMinutes = mins))
                                        }
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf(
                                "BANGLA" to "বাংলা",
                                "ENGLISH" to "English",
                                "GK" to "সাধারণ জ্ঞান",
                                "UNIT_B" to "B ইউনিট",
                                "UNIT_D" to "D ইউনিট",
                                "MIXED" to "Mixed"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = selectedSubject == key,
                                    onClick = {
                                        selectedSubject = key
                                        updateAndPersistSchedule(schedule.copy(subjectKey = key))
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }

                        if (isBreakPhase) {
                            Text(
                                text = "বিরতি চলছে (Break Time)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(196.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 12.dp.toPx()
                                val d = size.minDimension - stroke
                                val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                                drawArc(
                                    color = ringTrack,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = Size(d, d),
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.linearGradient(listOf(ringStart, ringEnd)),
                                    startAngle = -90f,
                                    sweepAngle = 360f * sessionFraction.coerceIn(0.01f, 1f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = Size(d, d),
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = timerDisplay,
                                    fontSize = 40.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isRunning) "চলছে..." else "প্রস্তুত",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { isRunning = !isRunning },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1.3f).height(50.dp).testTag("focus_start_pause_btn")
                            ) {
                                Icon(if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isRunning) "বিরতি" else "শুরু করুন", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    remainingSeconds = selectedModeMinutes * 60
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("রিসেট")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { focusLockMode = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Fullscreen, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ফোকাস লক", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    onLogFocusMinutes(15, selectedSubject)
                                    onToast("+১৫ মিনিট সফলভাবে যুক্ত হয়েছে!")
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Outlined.CheckCircle, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+১৫ মি. যোগ", maxLines = 1)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ফুলস্ক্রিনে অ্যাম্বিয়েন্ট ব্রিদিং লাইট", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = ambientBreath, onCheckedChange = { ambientBreath = it })
                        }
                    }
                }
            }

            // Subject-wise Breakdown
            item(key = "subject_breakdown") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text("আজকের বিষয়ভিত্তিক সময়", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val maxSub = subjectBreakdown.maxOf { it.second.second }.coerceAtLeast(30)
                        subjectBreakdown.forEach { (_, pair) ->
                            val (label, mins) = pair
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text("$mins মিনিট", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                LinearProgressIndicator(
                                    progress = { (mins.toFloat() / maxSub).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }

            // 7-day Weekly Chart
            item(key = "weekly_chart") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text("সাপ্তাহিক পড়াশোনার চার্ট (গত ৭ দিন)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val maxDay = weeklyBars.maxOf { it.second }.coerceAtLeast(60)
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.fillMaxWidth().height(120.dp)
                        ) {
                            weeklyBars.forEach { (label, mins) ->
                                val barFraction = (mins.toFloat() / maxDay).coerceIn(0.06f, 1f)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (mins > 0) "${mins}m" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(20.dp)
                                            .height((76f * barFraction).dp)
                                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                            .background(
                                                if (mins > 0) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                            )
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Night Revision Reminder + Pin Progress Widget
            item(key = "night_widget_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.Nightlight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("রাতের কুইক রিভিশন অ্যালার্ম", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        String.format(Locale.US, "প্রতিদিন রাত %02d:%02d — ১০ মি. ভুল রিভিউ", config.nightRevisionHour, config.nightRevisionMinute),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = config.nightRevisionEnabled,
                                onCheckedChange = { enabled ->
                                    onSaveNightRevision(enabled, config.nightRevisionHour, config.nightRevisionMinute)
                                }
                            )
                        }

                        AnimatedVisibility(visible = config.nightRevisionEnabled) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(21 to "রাত ৯:০০", 22 to "রাত ১০:০০", 23 to "রাত ১১:০০").forEach { (h, lbl) ->
                                    FilterChip(
                                        selected = config.nightRevisionHour == h,
                                        onClick = { onSaveNightRevision(true, h, 0) },
                                        label = { Text(lbl) },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    val mgr = context.getSystemService(AppWidgetManager::class.java)
                                    val comp = ComponentName(context, StudyProgressWidgetProvider::class.java)
                                    if (mgr != null && mgr.isRequestPinAppWidgetSupported) {
                                        StudyProgressWidgetProvider.updateAllWidgets(context)
                                        mgr.requestPinAppWidget(comp, null, null)
                                    } else {
                                        onToast("হোম স্ক্রিনে লং-প্রেস করে Widgets থেকে 'রাহাত ফোকাস' যোগ করুন।")
                                    }
                                } else {
                                    onToast("হোম স্ক্রিনে লং-প্রেস করে Widgets থেকে 'রাহাত ফোকাস' যোগ করুন।")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pin_progress_widget_btn")
                        ) {
                            Icon(Icons.Outlined.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("হোম স্ক্রিনে 'স্টাডি প্রোগ্রেস' উইজেট পিন করুন")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
