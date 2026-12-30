package com.example.data.local

import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class UniversityCountdownItem(
    val id: String,
    val shortCode: String,
    val nameBn: String,
    val unitLabel: String,
    val examDateMillis: Long, // 0L = not set yet
    val selectedForWidget: Boolean = true
) {
    fun daysRemaining(nowMillis: Long = System.currentTimeMillis()): Long? {
        if (examDateMillis <= 0L) return null
        val startCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val examCal = Calendar.getInstance().apply {
            timeInMillis = examDateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return ((examCal.timeInMillis - startCal.timeInMillis) / 86_400_000L)
    }
}

data class DailyReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = 7,
    val minute: Int = 0,
    val includeRoutine: Boolean = true,
    val includeVocab: Boolean = true,
    val includeExamCountdown: Boolean = true
)

data class RevisionNote(
    val id: String,
    val subject: String, // BANGLA | ENGLISH | GK
    val title: String,
    val frontPrompt: String,
    val content: String,
    val tag: String = "",
    val isBuiltIn: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

object CountdownDefaults {
    private fun futureDateMillis(daysFromNow: Int): Long =
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysFromNow)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    fun defaultUniversities(): List<UniversityCountdownItem> = listOf(
        UniversityCountdownItem("du_b", "DU-B", "ঢাকা বিশ্ববিদ্যালয়", "খ ইউনিট (কলা ও সামাজিক বিজ্ঞান)", 0L, true),
        UniversityCountdownItem("du_d", "DU-D", "ঢাকা বিশ্ববিদ্যালয় (বিভাগ পরিবর্তন)", "ঘ ইউনিট মানসম্মত প্রস্তুতি", 0L, false),
        UniversityCountdownItem("ju", "JU", "জাহাঙ্গীরনগর বিশ্ববিদ্যালয়", "বি ও সি ইউনিট", 0L, true),
        UniversityCountdownItem("ru", "RU", "রাজশাহী বিশ্ববিদ্যালয়", "এ ইউনিট (মানবিক)", 0L, true),
        UniversityCountdownItem("cu", "CU", "চট্টগ্রাম বিশ্ববিদ্যালয়", "বি ও ডি ইউনিট", 0L, false),
        UniversityCountdownItem("jnu", "JnU", "জগন্নাথ বিশ্ববিদ্যালয়", "বি ইউনিট", 0L, false),
        UniversityCountdownItem("gst", "GST", "গুচ্ছ বিশ্ববিদ্যালয় ভর্তি", "মানবিক (B ইউনিট)", 0L, true),
        UniversityCountdownItem("bup", "BUP", "বাংলাদেশ ইউনিভার্সিটি অব প্রফেশনালস", "FASS ও FSSS", 0L, false),
        UniversityCountdownItem("agri", "AGRI", "কৃষি গুচ্ছ / বিশেষ", "সম্মিলিত ভর্তি পরীক্ষা", 0L, false)
    )

    fun serializeCountdowns(items: List<UniversityCountdownItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("shortCode", item.shortCode)
                    put("nameBn", item.nameBn)
                    put("unitLabel", item.unitLabel)
                    put("examDateMillis", item.examDateMillis)
                    put("selectedForWidget", item.selectedForWidget)
                }
            )
        }
        return arr.toString()
    }

    fun deserializeCountdowns(raw: String?): List<UniversityCountdownItem> {
        if (raw.isNullOrBlank()) return defaultUniversities()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    add(
                        UniversityCountdownItem(
                            id = id,
                            shortCode = obj.optString("shortCode", id.uppercase()),
                            nameBn = obj.optString("nameBn", id),
                            unitLabel = obj.optString("unitLabel"),
                            examDateMillis = obj.optLong("examDateMillis", 0L),
                            selectedForWidget = obj.optBoolean("selectedForWidget", false)
                        )
                    )
                }
            }
            if (parsed.isEmpty()) defaultUniversities() else parsed
        }.getOrDefault(defaultUniversities())
    }

    fun demoSuggestedDate(days: Int = 45): Long = futureDateMillis(days)
}
