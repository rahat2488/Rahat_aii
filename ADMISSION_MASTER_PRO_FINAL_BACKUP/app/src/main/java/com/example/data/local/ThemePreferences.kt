package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppConstants
import com.example.data.model.FontScaleMode
import com.example.data.model.ThemeMode
import com.example.data.model.VocabAccent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.rahatPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rahat_ai_preferences"
)

data class RememberedStudent(
    val fullName: String,
    val phone: String,
    val hscRoll: String,
    val hscReg: String,
    val email: String = ""
)

/**
 * Full A-to-Z app customization configuration managed from the Admin Control Panel
 * and persisted locally via Jetpack DataStore.
 */
data class AppStudyConfig(
    val appTitle: String = AppConstants.APP_NAME,
    val appTagline: String = AppConstants.ORG_TAGLINE,
    val announcementEnabled: Boolean = false,
    val announcementText: String = "",
    val dailyQuote: String = "প্রতিদিনের ছোট ছোট চেষ্টা তোমাকে কাঙ্ক্ষিত বিশ্ববিদ্যালয়ের পথে এগিয়ে নেবে।",
    val dailyMcqTarget: Int = AppConstants.DAILY_MCQ_TARGET,
    val hundredMarkMinutes: Int = 60,
    val halfTimeForOthers: Boolean = true,
    val defaultPositiveMark: Double = 1.0,
    val defaultNegativeMark: Double = 0.25,
    val enableOmrGate: Boolean = true,
    val customPdfPromptExtra: String = "",
    val customTopicPromptExtra: String = "",
    val focusMinutesToday: Int = 0,
    val dailyFocusTargetHours: Int = 6,
    val examPresetCode: String = "DU",
    val nightRevisionEnabled: Boolean = false,
    val nightRevisionHour: Int = 22,
    val nightRevisionMinute: Int = 0,
    val focusSubjectMinutesJson: String = "{}",
    val focusWeeklyMinutesJson: String = "{}"
) {
    fun examDurationMinutes(questionCount: Int, positiveMark: Double = defaultPositiveMark): Int =
        AppConstants.calculateExamDurationMinutes(
            questionCount = questionCount,
            positiveMark = positiveMark,
            hundredMarkMinutes = hundredMarkMinutes,
            halfTimeForOthers = halfTimeForOthers
        )
}

class ThemePreferences(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme_mode")
    private val accentKey = stringPreferencesKey("vocab_accent")
    private val currentDayKey = intPreferencesKey("current_routine_day")
    private val selectedTopicsKey = stringSetPreferencesKey("selected_focus_topics")
    private val lastNameKey = stringPreferencesKey("last_student_name")
    private val lastPhoneKey = stringPreferencesKey("last_student_phone")
    private val lastHscRollKey = stringPreferencesKey("last_student_hsc_roll")
    private val lastHscRegKey = stringPreferencesKey("last_student_hsc_reg")
    private val lastEmailKey = stringPreferencesKey("last_student_email")

    // Admin-editable AppStudyConfig keys
    private val cfgTitleKey = stringPreferencesKey("cfg_app_title")
    private val cfgTaglineKey = stringPreferencesKey("cfg_app_tagline")
    private val cfgAnnounceEnabledKey = booleanPreferencesKey("cfg_announce_enabled")
    private val cfgAnnounceTextKey = stringPreferencesKey("cfg_announce_text")
    private val cfgDailyQuoteKey = stringPreferencesKey("cfg_daily_quote")
    private val cfgDailyTargetKey = intPreferencesKey("cfg_daily_mcq_target")
    private val cfgHundredMarkMinKey = intPreferencesKey("cfg_hundred_mark_minutes")
    private val cfgHalfTimeKey = booleanPreferencesKey("cfg_half_time_others")
    private val cfgPosMarkKey = doublePreferencesKey("cfg_default_pos_mark")
    private val cfgNegMarkKey = doublePreferencesKey("cfg_default_neg_mark")
    private val cfgOmrGateKey = booleanPreferencesKey("cfg_enable_omr_gate")
    private val cfgPdfPromptExtraKey = stringPreferencesKey("cfg_pdf_prompt_extra")
    private val cfgTopicPromptExtraKey = stringPreferencesKey("cfg_topic_prompt_extra")
    private val cfgFocusMinKey = intPreferencesKey("cfg_focus_minutes_today")
    private val cfgFocusDateKey = stringPreferencesKey("cfg_focus_date_key")
    private val cfgFocusTargetHoursKey = intPreferencesKey("cfg_focus_target_hours")
    private val cfgFocusSubjectJsonKey = stringPreferencesKey("cfg_focus_subject_json")
    private val cfgFocusWeeklyJsonKey = stringPreferencesKey("cfg_focus_weekly_json")
    private val cfgExamPresetCodeKey = stringPreferencesKey("cfg_exam_preset_code")
    private val cfgNightRevEnabledKey = booleanPreferencesKey("cfg_night_rev_enabled")
    private val cfgNightRevHourKey = intPreferencesKey("cfg_night_rev_hour")
    private val cfgNightRevMinuteKey = intPreferencesKey("cfg_night_rev_minute")
    private val fontScaleKey = stringPreferencesKey("font_scale_mode")
    private val countdownJsonKey = stringPreferencesKey("exam_countdowns_json")
    private val remEnabledKey = booleanPreferencesKey("daily_reminder_enabled")
    private val remHourKey = intPreferencesKey("daily_reminder_hour")
    private val remMinuteKey = intPreferencesKey("daily_reminder_minute")
    private val remRoutineKey = booleanPreferencesKey("daily_reminder_routine")
    private val remVocabKey = booleanPreferencesKey("daily_reminder_vocab")
    private val remExamKey = booleanPreferencesKey("daily_reminder_exam")

    val themeMode: Flow<ThemeMode> = context.rahatPrefsDataStore.data.map { prefs ->
        ThemeMode.fromRaw(prefs[themeKey])
    }

    val fontScaleMode: Flow<FontScaleMode> = context.rahatPrefsDataStore.data.map { prefs ->
        FontScaleMode.fromRaw(prefs[fontScaleKey])
    }

    val examCountdowns: Flow<List<UniversityCountdownItem>> = context.rahatPrefsDataStore.data.map { prefs ->
        CountdownDefaults.deserializeCountdowns(prefs[countdownJsonKey])
    }

    val dailyReminderSettings: Flow<DailyReminderSettings> = context.rahatPrefsDataStore.data.map { prefs ->
        DailyReminderSettings(
            enabled = prefs[remEnabledKey] ?: false,
            hour = (prefs[remHourKey] ?: 7).coerceIn(0, 23),
            minute = (prefs[remMinuteKey] ?: 0).coerceIn(0, 59),
            includeRoutine = prefs[remRoutineKey] ?: true,
            includeVocab = prefs[remVocabKey] ?: true,
            includeExamCountdown = prefs[remExamKey] ?: true
        )
    }

    val vocabAccent: Flow<VocabAccent> = context.rahatPrefsDataStore.data.map { prefs ->
        if (prefs[accentKey] == VocabAccent.US.name) VocabAccent.US else VocabAccent.UK
    }

    val currentRoutineDay: Flow<Int> = context.rahatPrefsDataStore.data.map { prefs ->
        (prefs[currentDayKey] ?: 1).coerceIn(1, 22)
    }

    val selectedTopics: Flow<Set<String>> = context.rahatPrefsDataStore.data.map { prefs ->
        prefs[selectedTopicsKey] ?: emptySet()
    }

    val rememberedStudent: Flow<RememberedStudent?> = context.rahatPrefsDataStore.data.map { prefs ->
        val roll = prefs[lastHscRollKey].orEmpty()
        val reg = prefs[lastHscRegKey].orEmpty()
        if (roll.isBlank() && reg.isBlank()) null
        else RememberedStudent(
            fullName = prefs[lastNameKey].orEmpty(),
            phone = prefs[lastPhoneKey].orEmpty(),
            hscRoll = roll,
            hscReg = reg,
            email = prefs[lastEmailKey].orEmpty()
        )
    }

    val appConfig: Flow<AppStudyConfig> = context.rahatPrefsDataStore.data.map { prefs ->
        AppStudyConfig(
            appTitle = prefs[cfgTitleKey]?.takeIf { it.isNotBlank() } ?: AppConstants.APP_NAME,
            appTagline = prefs[cfgTaglineKey]?.takeIf { it.isNotBlank() } ?: AppConstants.ORG_TAGLINE,
            announcementEnabled = prefs[cfgAnnounceEnabledKey] ?: false,
            announcementText = prefs[cfgAnnounceTextKey].orEmpty(),
            dailyQuote = prefs[cfgDailyQuoteKey]?.takeIf { it.isNotBlank() }
                ?: "প্রতিদিনের ছোট ছোট চেষ্টা তোমাকে কাঙ্ক্ষিত বিশ্ববিদ্যালয়ের পথে এগিয়ে নেবে।",
            dailyMcqTarget = (prefs[cfgDailyTargetKey] ?: AppConstants.DAILY_MCQ_TARGET).coerceIn(20, 2000),
            hundredMarkMinutes = (prefs[cfgHundredMarkMinKey] ?: 60).coerceIn(10, 240),
            halfTimeForOthers = prefs[cfgHalfTimeKey] ?: true,
            defaultPositiveMark = (prefs[cfgPosMarkKey] ?: 1.0).coerceIn(0.25, 10.0),
            defaultNegativeMark = (prefs[cfgNegMarkKey] ?: 0.25).coerceIn(0.0, 5.0),
            enableOmrGate = prefs[cfgOmrGateKey] ?: true,
            customPdfPromptExtra = prefs[cfgPdfPromptExtraKey].orEmpty(),
            customTopicPromptExtra = prefs[cfgTopicPromptExtraKey].orEmpty(),
            focusMinutesToday = run {
                val today = todayDateKey()
                if (prefs[cfgFocusDateKey] == today) (prefs[cfgFocusMinKey] ?: 0).coerceAtLeast(0) else 0
            },
            dailyFocusTargetHours = (prefs[cfgFocusTargetHoursKey] ?: 6).coerceIn(1, 16),
            examPresetCode = prefs[cfgExamPresetCodeKey]?.takeIf { it.isNotBlank() } ?: "DU",
            nightRevisionEnabled = prefs[cfgNightRevEnabledKey] ?: false,
            nightRevisionHour = (prefs[cfgNightRevHourKey] ?: 22).coerceIn(0, 23),
            nightRevisionMinute = (prefs[cfgNightRevMinuteKey] ?: 0).coerceIn(0, 59),
            focusSubjectMinutesJson = prefs[cfgFocusSubjectJsonKey].orEmpty().ifBlank { "{}" },
            focusWeeklyMinutesJson = prefs[cfgFocusWeeklyJsonKey].orEmpty().ifBlank { "{}" }
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.rahatPrefsDataStore.edit { it[themeKey] = mode.name }
    }

    suspend fun setVocabAccent(accent: VocabAccent) {
        context.rahatPrefsDataStore.edit { it[accentKey] = accent.name }
    }

    suspend fun setCurrentRoutineDay(day: Int) {
        context.rahatPrefsDataStore.edit { it[currentDayKey] = day.coerceIn(1, 22) }
    }

    suspend fun toggleFocusTopic(topic: String) {
        val clean = topic.trim()
        if (clean.isEmpty()) return
        context.rahatPrefsDataStore.edit { prefs ->
            val current = prefs[selectedTopicsKey] ?: emptySet()
            prefs[selectedTopicsKey] = if (clean in current) current - clean else current + clean
        }
    }

    suspend fun saveRememberedStudent(student: RememberedStudent) {
        context.rahatPrefsDataStore.edit { prefs ->
            if (student.fullName.isNotBlank()) prefs[lastNameKey] = student.fullName.trim()
            if (student.phone.isNotBlank()) prefs[lastPhoneKey] = student.phone.trim()
            if (student.hscRoll.isNotBlank()) prefs[lastHscRollKey] = student.hscRoll.trim()
            if (student.hscReg.isNotBlank()) prefs[lastHscRegKey] = student.hscReg.trim()
            if (student.email.isNotBlank()) prefs[lastEmailKey] = student.email.trim()
        }
    }

    suspend fun saveAppConfig(config: AppStudyConfig) {
        context.rahatPrefsDataStore.edit { prefs ->
            prefs[cfgTitleKey] = config.appTitle.trim().ifBlank { AppConstants.APP_NAME }
            prefs[cfgTaglineKey] = config.appTagline.trim().ifBlank { AppConstants.ORG_TAGLINE }
            prefs[cfgAnnounceEnabledKey] = config.announcementEnabled
            prefs[cfgAnnounceTextKey] = config.announcementText.trim()
            prefs[cfgDailyQuoteKey] = config.dailyQuote.trim()
            prefs[cfgDailyTargetKey] = config.dailyMcqTarget.coerceIn(20, 2000)
            prefs[cfgHundredMarkMinKey] = config.hundredMarkMinutes.coerceIn(10, 240)
            prefs[cfgHalfTimeKey] = config.halfTimeForOthers
            prefs[cfgPosMarkKey] = config.defaultPositiveMark.coerceIn(0.25, 10.0)
            prefs[cfgNegMarkKey] = config.defaultNegativeMark.coerceIn(0.0, 5.0)
            prefs[cfgOmrGateKey] = config.enableOmrGate
            prefs[cfgPdfPromptExtraKey] = config.customPdfPromptExtra.trim()
            prefs[cfgTopicPromptExtraKey] = config.customTopicPromptExtra.trim()
        }
    }

    suspend fun resetAppConfig() {
        saveAppConfig(AppStudyConfig())
    }

    private fun todayDateKey(): String {
        val cal = java.util.Calendar.getInstance()
        val y = cal.get(java.util.Calendar.YEAR)
        val m = cal.get(java.util.Calendar.MONTH) + 1
        val d = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return String.format(java.util.Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    suspend fun addFocusMinutes(minutes: Int, subjectKey: String = "MIXED") {
        if (minutes <= 0) return
        val today = todayDateKey()
        var newToday = 0
        var targetHours = 6
        context.rahatPrefsDataStore.edit { prefs ->
            val savedDate = prefs[cfgFocusDateKey].orEmpty()
            val currentToday = if (savedDate == today) (prefs[cfgFocusMinKey] ?: 0) else 0
            newToday = (currentToday + minutes).coerceAtMost(1440)
            targetHours = (prefs[cfgFocusTargetHoursKey] ?: 6).coerceIn(1, 16)
            prefs[cfgFocusDateKey] = today
            prefs[cfgFocusMinKey] = newToday

            // Update per-subject total minutes (today's breakdown)
            val subObj = runCatching {
                org.json.JSONObject(if (savedDate == today) prefs[cfgFocusSubjectJsonKey].orEmpty().ifBlank { "{}" } else "{}")
            }.getOrDefault(org.json.JSONObject())
            val key = subjectKey.uppercase().ifBlank { "MIXED" }
            subObj.put(key, (subObj.optInt(key, 0) + minutes).coerceAtMost(1440))
            prefs[cfgFocusSubjectJsonKey] = subObj.toString()

            // Update 7-day weekly history map
            val weekObj = runCatching {
                org.json.JSONObject(prefs[cfgFocusWeeklyJsonKey].orEmpty().ifBlank { "{}" })
            }.getOrDefault(org.json.JSONObject())
            weekObj.put(today, newToday)
            // Trim to keep latest 14 entries
            val keys = weekObj.keys().asSequence().toList().sorted()
            if (keys.size > 14) {
                keys.take(keys.size - 14).forEach { weekObj.remove(it) }
            }
            prefs[cfgFocusWeeklyJsonKey] = weekObj.toString()
        }
        mirrorFocusWidgetPrefs(focusMinutes = newToday, targetHours = targetHours)
    }

    suspend fun setDailyFocusTargetHours(hours: Int) {
        val safe = hours.coerceIn(1, 16)
        var currentMinutes = 0
        val today = todayDateKey()
        context.rahatPrefsDataStore.edit { prefs ->
            prefs[cfgFocusTargetHoursKey] = safe
            currentMinutes = if (prefs[cfgFocusDateKey] == today) (prefs[cfgFocusMinKey] ?: 0) else 0
        }
        mirrorFocusWidgetPrefs(focusMinutes = currentMinutes, targetHours = safe)
    }

    suspend fun setExamPreset(code: String, positiveMark: Double, negativeMark: Double) {
        context.rahatPrefsDataStore.edit { prefs ->
            prefs[cfgExamPresetCodeKey] = code.uppercase().ifBlank { "DU" }
            prefs[cfgPosMarkKey] = positiveMark.coerceIn(0.25, 10.0)
            prefs[cfgNegMarkKey] = negativeMark.coerceIn(0.0, 5.0)
        }
    }

    suspend fun saveNightRevisionSettings(enabled: Boolean, hour: Int, minute: Int) {
        val safeH = hour.coerceIn(0, 23)
        val safeM = minute.coerceIn(0, 59)
        context.rahatPrefsDataStore.edit { prefs ->
            prefs[cfgNightRevEnabledKey] = enabled
            prefs[cfgNightRevHourKey] = safeH
            prefs[cfgNightRevMinuteKey] = safeM
        }
        context.getSharedPreferences(WIDGET_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(WIDGET_KEY_NIGHT_REV_ENABLED, enabled)
            .putInt(WIDGET_KEY_NIGHT_REV_HOUR, safeH)
            .putInt(WIDGET_KEY_NIGHT_REV_MINUTE, safeM)
            .apply()
    }

    fun mirrorFocusWidgetPrefs(
        focusMinutes: Int? = null,
        targetHours: Int? = null,
        streakDays: Int? = null,
        todayPct: Int? = null
    ) {
        val editor = context.getSharedPreferences(WIDGET_PREFS_NAME, Context.MODE_PRIVATE).edit()
        focusMinutes?.let { editor.putInt(WIDGET_KEY_FOCUS_MIN_TODAY, it.coerceAtLeast(0)) }
        targetHours?.let { editor.putInt(WIDGET_KEY_FOCUS_TARGET_HRS, it.coerceIn(1, 16)) }
        streakDays?.let { editor.putInt(WIDGET_KEY_STREAK_DAYS, it.coerceAtLeast(0)) }
        todayPct?.let { editor.putInt(WIDGET_KEY_TODAY_PCT, it.coerceIn(0, 100)) }
        editor.apply()
    }

    suspend fun setFontScaleMode(mode: FontScaleMode) {
        context.rahatPrefsDataStore.edit { it[fontScaleKey] = mode.name }
    }

    suspend fun saveExamCountdowns(items: List<UniversityCountdownItem>) {
        val json = CountdownDefaults.serializeCountdowns(items)
        context.rahatPrefsDataStore.edit { it[countdownJsonKey] = json }
        // Mirror lightweight copy to SharedPreferences for synchronous AppWidgetProvider reads
        context.getSharedPreferences(WIDGET_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(WIDGET_KEY_COUNTDOWNS, json)
            .apply()
    }

    suspend fun saveDailyReminderSettings(settings: DailyReminderSettings) {
        context.rahatPrefsDataStore.edit { prefs ->
            prefs[remEnabledKey] = settings.enabled
            prefs[remHourKey] = settings.hour.coerceIn(0, 23)
            prefs[remMinuteKey] = settings.minute.coerceIn(0, 59)
            prefs[remRoutineKey] = settings.includeRoutine
            prefs[remVocabKey] = settings.includeVocab
            prefs[remExamKey] = settings.includeExamCountdown
        }
        context.getSharedPreferences(WIDGET_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(WIDGET_KEY_REM_ENABLED, settings.enabled)
            .putInt(WIDGET_KEY_REM_HOUR, settings.hour.coerceIn(0, 23))
            .putInt(WIDGET_KEY_REM_MINUTE, settings.minute.coerceIn(0, 59))
            .putBoolean(WIDGET_KEY_REM_ROUTINE, settings.includeRoutine)
            .putBoolean(WIDGET_KEY_REM_VOCAB, settings.includeVocab)
            .putBoolean(WIDGET_KEY_REM_EXAM, settings.includeExamCountdown)
            .apply()
    }

    companion object {
        const val WIDGET_PREFS_NAME = "rahat_countdown_widget_prefs"
        const val WIDGET_KEY_COUNTDOWNS = "countdowns_json"
        const val WIDGET_KEY_REM_ENABLED = "rem_enabled"
        const val WIDGET_KEY_REM_HOUR = "rem_hour"
        const val WIDGET_KEY_REM_MINUTE = "rem_minute"
        const val WIDGET_KEY_REM_ROUTINE = "rem_routine"
        const val WIDGET_KEY_REM_VOCAB = "rem_vocab"
        const val WIDGET_KEY_REM_EXAM = "rem_exam"
        const val WIDGET_KEY_FOCUS_MIN_TODAY = "focus_min_today"
        const val WIDGET_KEY_FOCUS_TARGET_HRS = "focus_target_hrs"
        const val WIDGET_KEY_STREAK_DAYS = "streak_days"
        const val WIDGET_KEY_TODAY_PCT = "today_pct"
        const val WIDGET_KEY_NIGHT_REV_ENABLED = "night_rev_enabled"
        const val WIDGET_KEY_NIGHT_REV_HOUR = "night_rev_hour"
        const val WIDGET_KEY_NIGHT_REV_MINUTE = "night_rev_minute"
    }
}
