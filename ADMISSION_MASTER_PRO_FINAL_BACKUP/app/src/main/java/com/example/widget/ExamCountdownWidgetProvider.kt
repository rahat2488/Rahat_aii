package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.CountdownDefaults
import com.example.data.local.ThemePreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExamCountdownWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(widgetId, buildRemoteViews(context))
        }
    }

    companion object {
        private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ExamCountdownWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val views = buildRemoteViews(context)
                for (id in ids) {
                    manager.updateAppWidget(id, views)
                }
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = AppWidgetManager.getInstance(context)
                if (!manager.isRequestPinAppWidgetSupported) {
                    false
                } else {
                    val provider = ComponentName(context, ExamCountdownWidgetProvider::class.java)
                    manager.requestPinAppWidget(provider, null, null)
                }
            } else {
                false
            }
        }

        private fun buildRemoteViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_exam_countdown)
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_SECTION, "countdown")
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                401,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            val prefs = context.getSharedPreferences(
                ThemePreferences.WIDGET_PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val items = CountdownDefaults.deserializeCountdowns(
                prefs.getString(ThemePreferences.WIDGET_KEY_COUNTDOWNS, null)
            )
            val now = System.currentTimeMillis()
            val selectedWithDate = items
                .filter { it.selectedForWidget && it.examDateMillis > 0L }
                .sortedBy { it.examDateMillis }
            val fallbackWithDate = items
                .filter { it.examDateMillis > 0L }
                .sortedBy { it.examDateMillis }
            val display = if (selectedWithDate.isNotEmpty()) selectedWithDate else fallbackWithDate

            if (display.isEmpty()) {
                views.setTextViewText(R.id.widget_row_1, "এখনো পরীক্ষার তারিখ সেট হয়নি")
                views.setTextViewText(R.id.widget_row_1_sub, "ট্যাপ করে বিশ্ববিদ্যালয় ও তারিখ বেছে নিন")
                views.setViewVisibility(R.id.widget_row_1_sub, View.VISIBLE)
                views.setViewVisibility(R.id.widget_row_2, View.GONE)
                views.setViewVisibility(R.id.widget_row_3, View.GONE)
            } else {
                val first = display[0]
                val d1 = first.daysRemaining(now) ?: 0L
                val status1 = when {
                    d1 > 0 -> "বাকি $d1 দিন"
                    d1 == 0L -> "আজই পরীক্ষা!"
                    else -> "সম্পন্ন"
                }
                views.setTextViewText(R.id.widget_row_1, "${first.shortCode} • ${first.nameBn}")
                views.setTextViewText(
                    R.id.widget_row_1_sub,
                    "$status1  •  তারিখ: ${dateFormat.format(Date(first.examDateMillis))}"
                )
                views.setViewVisibility(R.id.widget_row_1_sub, View.VISIBLE)

                if (display.size >= 2) {
                    val second = display[1]
                    val d2 = second.daysRemaining(now) ?: 0L
                    val s2 = if (d2 > 0) "বাকি $d2 দিন" else if (d2 == 0L) "আজ!" else "সম্পন্ন"
                    views.setTextViewText(
                        R.id.widget_row_2,
                        "${second.shortCode}: $s2 (${dateFormat.format(Date(second.examDateMillis))})"
                    )
                    views.setViewVisibility(R.id.widget_row_2, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.widget_row_2, View.GONE)
                }

                if (display.size >= 3) {
                    val third = display[2]
                    val d3 = third.daysRemaining(now) ?: 0L
                    val s3 = if (d3 > 0) "বাকি $d3 দিন" else if (d3 == 0L) "আজ!" else "সম্পন্ন"
                    views.setTextViewText(
                        R.id.widget_row_3,
                        "${third.shortCode}: $s3 (${dateFormat.format(Date(third.examDateMillis))})"
                    )
                    views.setViewVisibility(R.id.widget_row_3, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.widget_row_3, View.GONE)
                }
            }
            return views
        }
    }
}
