package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.ThemePreferences
import java.util.Locale

class StudyProgressWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { appWidgetId ->
            appWidgetManager.updateAppWidget(appWidgetId, buildViews(context))
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, StudyProgressWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val views = buildViews(context)
                ids.forEach { manager.updateAppWidget(it, views) }
            }
        }

        private fun buildViews(context: Context): RemoteViews {
            val prefs = context.getSharedPreferences(
                ThemePreferences.WIDGET_PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val focusMin = prefs.getInt(ThemePreferences.WIDGET_KEY_FOCUS_MIN_TODAY, 0)
            val targetHrs = prefs.getInt(ThemePreferences.WIDGET_KEY_FOCUS_TARGET_HRS, 6).coerceIn(1, 16)
            val streakDays = prefs.getInt(ThemePreferences.WIDGET_KEY_STREAK_DAYS, 0)
            val todayPct = prefs.getInt(ThemePreferences.WIDGET_KEY_TODAY_PCT, 0)

            val doneHrs = String.format(Locale.US, "%.1f", focusMin / 60.0)
            val targetMin = targetHrs * 60
            val focusPct = ((focusMin.toFloat() / targetMin) * 100f).toInt().coerceIn(0, 100)

            val views = RemoteViews(context.packageName, R.layout.widget_study_progress)
            views.setTextViewText(R.id.widget_progress_title, "রাহাত অ্যাডমিশন • ফোকাস $focusPct%")
            views.setTextViewText(R.id.widget_progress_hours, "$doneHrs / $targetHrs ঘণ্টা")
            views.setTextViewText(
                R.id.widget_progress_sub,
                "আজকের লক্ষ্য: $todayPct% • স্ট্রাইক: $streakDays দিন"
            )

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                8201,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_progress_root, pendingIntent)
            return views
        }
    }
}
