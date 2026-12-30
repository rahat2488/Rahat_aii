package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.DailyReminderSettings
import com.example.data.local.UniversityCountdownItem
import com.example.notifications.DailyReminderScheduler
import com.example.ui.theme.MonoFontFamily
import com.example.widget.ExamCountdownWidgetProvider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun CountdownReminderScreen(
    items: List<UniversityCountdownItem>,
    reminderSettings: DailyReminderSettings,
    onSaveItems: (List<UniversityCountdownItem>) -> Unit,
    onSaveReminder: (DailyReminderSettings) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }
    var showAddDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val updated = reminderSettings.copy(enabled = true)
            onSaveReminder(updated)
            DailyReminderScheduler.schedule(context, updated)
            onToast("দৈনিক রিমাইন্ডার চালু করা হয়েছে!")
        } else {
            onToast("নোটিফিকেশন অনুমতি না দেওয়ায় রিমাইন্ডার চালু করা যায়নি।")
        }
    }

    fun enableReminderWithPermissionCheck(settings: DailyReminderSettings) {
        if (settings.enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        onSaveReminder(settings)
        DailyReminderScheduler.schedule(context, settings)
        onToast(if (settings.enabled) "দৈনিক রিমাইন্ডার সেভ হয়েছে!" else "দৈনিক রিমাইন্ডার বন্ধ হয়েছে।")
    }

    fun openDatePicker(item: UniversityCountdownItem) {
        val cal = Calendar.getInstance().apply {
            if (item.examDateMillis > 0L) timeInMillis = item.examDateMillis
        }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val picked = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 10, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                val updated = items.map {
                    if (it.id == item.id) it.copy(examDateMillis = picked) else it
                }
                onSaveItems(updated)
                ExamCountdownWidgetProvider.updateAllWidgets(context)
                onToast("${item.nameBn}-এর তারিখ আপডেট হয়েছে ও উইজেট রিফ্রেশ হয়েছে!")
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val widgetPreviewList = remember(items) {
        val chosen = items.filter { it.selectedForWidget && it.examDateMillis > 0L }
            .sortedBy { it.examDateMillis }
        if (chosen.isNotEmpty()) chosen else items.filter { it.examDateMillis > 0L }.sortedBy { it.examDateMillis }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header bar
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
                    modifier = Modifier.testTag("countdown_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ভর্তি পরীক্ষার কাউন্টডাউন",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "হোম স্ক্রিন উইজেট ও দৈনিক রিমাইন্ডার",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("countdown_add_uni_btn")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "বিশ্ববিদ্যালয় যোগ করুন")
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Live Home Screen Widget Preview & Pin Card
            item(key = "widget_pin_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
                                    )
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "ফোনের হোম স্ক্রিন পপ-আপ উইজেট প্রিভিউ",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Dark preview matching real AppWidget
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.inverseSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Text(
                                    text = "ভর্তি পরীক্ষার কাউন্টডাউন • রাহাত AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (widgetPreviewList.isEmpty()) {
                                    Text(
                                        text = "নিচে থেকে বিশ্ববিদ্যালয়ের পরীক্ষার তারিখ সেট করুন ও উইজেটের জন্য টিক দিন।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.inverseOnSurface
                                    )
                                } else {
                                    widgetPreviewList.take(3).forEachIndexed { idx, uni ->
                                        val d = uni.daysRemaining() ?: 0L
                                        val leftLabel = when {
                                            d > 0 -> "বাকি $d দিন"
                                            d == 0L -> "আজই পরীক্ষা!"
                                            else -> "সম্পন্ন"
                                        }
                                        Text(
                                            text = "${uni.shortCode} • ${uni.nameBn}: $leftLabel (${dateFormat.format(Date(uni.examDateMillis))})",
                                            style = if (idx == 0) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelSmall,
                                            fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.inverseOnSurface
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                ExamCountdownWidgetProvider.updateAllWidgets(context)
                                val ok = ExamCountdownWidgetProvider.requestPinWidget(context)
                                if (ok) {
                                    onToast("হোম স্ক্রিনে উইজেট যুক্ত করার পপ-আপ খোলা হয়েছে!")
                                } else {
                                    onToast("আপনার লঞ্চার থেকে 'Widgets → রাহাত অ্যাডমিশন' চেপে হোম স্ক্রিনে বসিয়ে নিন।")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pin_countdown_widget_btn")
                        ) {
                            Icon(Icons.Outlined.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("ফোনের হোম স্ক্রিনে পিন / পপ-আপ করুন")
                        }
                    }
                }
            }

            // Daily Reminder Settings Card
            item(key = "daily_reminder_card") {
                val formattedTime = "%02d:%02d".format(reminderSettings.hour, reminderSettings.minute)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "দৈনিক স্টাডি রিমাইন্ডার",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "প্রতিদিন $formattedTime-এ নোটিফিকেশন",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = reminderSettings.enabled,
                                onCheckedChange = { enabled ->
                                    enableReminderWithPermissionCheck(reminderSettings.copy(enabled = enabled))
                                },
                                modifier = Modifier.testTag("reminder_enable_switch")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            enableReminderWithPermissionCheck(
                                                reminderSettings.copy(hour = hour, minute = minute, enabled = true)
                                            )
                                        },
                                        reminderSettings.hour,
                                        reminderSettings.minute,
                                        false
                                    ).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("reminder_time_picker_btn")
                            ) {
                                Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("সময়: $formattedTime", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        DailyReminderScheduler.showReminderNotification(context, isTest = true)
                                        onToast("টেস্ট নোটিফিকেশন পাঠানো হয়েছে!")
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("reminder_test_btn")
                            ) {
                                Text("টেস্ট নোটিফিকেশন", maxLines = 1)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ReminderTopicCheck("রুটিন", reminderSettings.includeRoutine) { checked ->
                                enableReminderWithPermissionCheck(reminderSettings.copy(includeRoutine = checked))
                            }
                            ReminderTopicCheck("ভোকাব", reminderSettings.includeVocab) { checked ->
                                enableReminderWithPermissionCheck(reminderSettings.copy(includeVocab = checked))
                            }
                            ReminderTopicCheck("পরীক্ষা", reminderSettings.includeExamCountdown) { checked ->
                                enableReminderWithPermissionCheck(reminderSettings.copy(includeExamCountdown = checked))
                            }
                        }
                    }
                }
            }

            item(key = "unis_section_header") {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "বিশ্ববিদ্যালয় বাছাই ও পরীক্ষার তারিখ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "টিক = উইজেটে দেখাবে",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(items, key = { it.id }) { uni ->
                val daysLeft = uni.daysRemaining()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (uni.selectedForWidget && uni.examDateMillis > 0L)
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Checkbox(
                            checked = uni.selectedForWidget,
                            onCheckedChange = { checked ->
                                val updated = items.map {
                                    if (it.id == uni.id) it.copy(selectedForWidget = checked) else it
                                }
                                onSaveItems(updated)
                                ExamCountdownWidgetProvider.updateAllWidgets(context)
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${uni.nameBn} (${uni.shortCode})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = uni.unitLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (uni.examDateMillis > 0L && daysLeft != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                daysLeft > 0 -> "বাকি $daysLeft দিন"
                                                daysLeft == 0L -> "আজই পরীক্ষা!"
                                                else -> "সম্পন্ন"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = dateFormat.format(Date(uni.examDateMillis)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = "তারিখ সেট করা হয়নি",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { openDatePicker(uni) },
                            modifier = Modifier.testTag("pick_date_${uni.id}")
                        ) {
                            Icon(
                                Icons.Outlined.CalendarMonth,
                                contentDescription = "পরীক্ষার তারিখ সেট করুন",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (uni.id.startsWith("custom_")) {
                            IconButton(
                                onClick = {
                                    val updated = items.filterNot { it.id == uni.id }
                                    onSaveItems(updated)
                                    ExamCountdownWidgetProvider.updateAllWidgets(context)
                                }
                            ) {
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

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("নতুন বিশ্ববিদ্যালয় যোগ করুন", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("বিশ্ববিদ্যালয়ের নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase().take(6) },
                        label = { Text("সংক্ষিপ্ত কোড (যেমন KU, BRUR)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("ইউনিট (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val added = UniversityCountdownItem(
                            id = "custom_${UUID.randomUUID().toString().take(8)}",
                            shortCode = code.ifBlank { name.take(4).uppercase() },
                            nameBn = name.trim(),
                            unitLabel = unit.trim().ifBlank { "ভর্তি পরীক্ষা" },
                            examDateMillis = 0L,
                            selectedForWidget = true
                        )
                        onSaveItems(items + added)
                        showAddDialog = false
                    }
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("যোগ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun ReminderTopicCheck(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
