package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.CountdownDefaults
import com.example.data.local.DailyReminderSettings
import com.example.data.local.ThemePreferences
import com.example.widget.ExamCountdownWidgetProvider
import java.util.Calendar

object DailyReminderScheduler {
    const val CHANNEL_ID = "rahat_daily_study_reminders"
    private const val ALARM_REQUEST_CODE = 7001
    private const val NOTIFICATION_ID = 7002
    private const val NIGHT_ALARM_REQUEST_CODE = 7011
    private const val NIGHT_NOTIFICATION_ID = 7012
    const val EXTRA_IS_NIGHT_REVISION = "extra_is_night_revision"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "দৈনিক পড়াশোনা ও পরীক্ষার রিমাইন্ডার",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "রুটিন, ভোকাবুলারি এবং ভর্তি পরীক্ষার কাউন্টডাউন নোটিফিকেশন"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun schedule(context: Context, settings: DailyReminderSettings) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, DailyReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)

        if (!settings.enabled) return

        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, settings.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, settings.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis

        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                trigger,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        }
    }

    fun showReminderNotification(context: Context, isTest: Boolean = false) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val prefs = context.getSharedPreferences(
            ThemePreferences.WIDGET_PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val includeRoutine = prefs.getBoolean(ThemePreferences.WIDGET_KEY_REM_ROUTINE, true)
        val includeVocab = prefs.getBoolean(ThemePreferences.WIDGET_KEY_REM_VOCAB, true)
        val includeExam = prefs.getBoolean(ThemePreferences.WIDGET_KEY_REM_EXAM, true)

        val parts = mutableListOf<String>()
        if (includeExam) {
            val nearest = CountdownDefaults.deserializeCountdowns(
                prefs.getString(ThemePreferences.WIDGET_KEY_COUNTDOWNS, null)
            ).filter { it.examDateMillis > System.currentTimeMillis() }
                .minByOrNull { it.examDateMillis }
            if (nearest != null) {
                val days = nearest.daysRemaining() ?: 0L
                parts.add("${nearest.nameBn} বাকি $days দিন")
            }
        }
        if (includeRoutine) parts.add("আজকের ২২ দিনের রুটিন ও প্রশ্নব্যাংক অনুশীলন")
        if (includeVocab) parts.add("১০টি ভোকাবুলারি ও ১ মিনিট স্পিড ড্রিল")

        val body = if (parts.isEmpty()) {
            "আজকের ভর্তি প্রস্তুতি শুরু করার সেরা সময় এখন!"
        } else {
            parts.joinToString(" • ")
        }
        val title = if (isTest) "টেস্ট রিমাইন্ডার — রাহাত অ্যাডমিশন" else "আজকের পড়ার সময় হয়েছে!"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            ALARM_REQUEST_CODE + 10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    fun scheduleNightRevision(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            putExtra(EXTRA_IS_NIGHT_REVISION, true)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NIGHT_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        if (!enabled) return

        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis

        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                trigger,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        }
    }

    fun showNightRevisionNotification(context: Context) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NIGHT_ALARM_REQUEST_CODE + 10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("রাতের কুইক রিভিশন — ১০ মিনিট")
            .setContentText("ঘুমানোর আগে আজকের ভুল প্রশ্ন ও ফ্ল্যাশকার্ড একবার দেখে নিন!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NIGHT_NOTIFICATION_ID, notification)
        }
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.getBooleanExtra(DailyReminderScheduler.EXTRA_IS_NIGHT_REVISION, false)) {
            DailyReminderScheduler.showNightRevisionNotification(context)
        } else {
            ExamCountdownWidgetProvider.updateAllWidgets(context)
            DailyReminderScheduler.showReminderNotification(context, isTest = false)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences(
            ThemePreferences.WIDGET_PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val settings = DailyReminderSettings(
            enabled = prefs.getBoolean(ThemePreferences.WIDGET_KEY_REM_ENABLED, false),
            hour = prefs.getInt(ThemePreferences.WIDGET_KEY_REM_HOUR, 7),
            minute = prefs.getInt(ThemePreferences.WIDGET_KEY_REM_MINUTE, 0),
            includeRoutine = prefs.getBoolean(ThemePreferences.WIDGET_KEY_REM_ROUTINE, true),
            includeVocab = prefs.getBoolean(ThemePreferences.WIDGET_KEY_REM_VOCAB, true),
            includeExamCountdown = prefs.getBoolean(ThemePreferences.WIDGET_KEY_REM_EXAM, true)
        )
        DailyReminderScheduler.schedule(context, settings)
        DailyReminderScheduler.scheduleNightRevision(
            context = context,
            enabled = prefs.getBoolean(ThemePreferences.WIDGET_KEY_NIGHT_REV_ENABLED, false),
            hour = prefs.getInt(ThemePreferences.WIDGET_KEY_NIGHT_REV_HOUR, 22),
            minute = prefs.getInt(ThemePreferences.WIDGET_KEY_NIGHT_REV_MINUTE, 0)
        )
        ExamCountdownWidgetProvider.updateAllWidgets(context)
        com.example.widget.StudyProgressWidgetProvider.updateAllWidgets(context)
    }
}
