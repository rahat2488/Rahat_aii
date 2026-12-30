package com.example.data.model

enum class PlanTaskKind(val labelBn: String) {
    QUESTION_BANK("প্রশ্নব্যাংক"),
    MODEL_TEST("মডেল টেস্ট")
}

data class PlanTaskSpec(
    val dayNumber: Int,
    val orderInDay: Int,
    val slotCode: String,
    val unitCode: String,
    val kind: PlanTaskKind,
    val exactTitle: String
) {
    val taskKey: String
        get() = "d${dayNumber.toString().padStart(2, '0')}_$slotCode"

    val vaultCategory: VaultCategory
        get() = if (kind == PlanTaskKind.MODEL_TEST) VaultCategory.MODEL_TEST else VaultCategory.QUESTION_BANK

    val shortBadge: String
        get() = if (kind == PlanTaskKind.MODEL_TEST) "MT-$orderInDay" else "QB-$orderInDay"
}

data class PlanDaySpec(
    val dayNumber: Int,
    val dayLabel: String,
    val unitCode: String,
    val tasks: List<PlanTaskSpec>
) {
    val unitLabelBn: String
        get() = "$unitCode ইউনিট"
}

data class StudyPlanProgressSnapshot(
    val completedTaskKeys: Set<String> = emptySet(),
    val inProgressTaskKeys: Set<String> = emptySet()
) {
    fun isCompleted(taskKey: String): Boolean = taskKey in completedTaskKeys

    fun isInProgress(taskKey: String): Boolean =
        taskKey in inProgressTaskKeys && taskKey !in completedTaskKeys

    fun dayCompletedCount(dayNumber: Int): Int {
        val day = Chittagong20DayPlan.dayFor(dayNumber) ?: return 0
        return day.tasks.count { it.taskKey in completedTaskKeys }
    }

    fun dayProgressPercent(dayNumber: Int): Int =
        ((dayCompletedCount(dayNumber) * 100) / 4).coerceIn(0, 100)

    fun isDayCompleted(dayNumber: Int): Boolean =
        dayCompletedCount(dayNumber) >= 4

    val totalCompletedTasks: Int
        get() = Chittagong20DayPlan.allTasks.count { it.taskKey in completedTaskKeys }

    val totalTasks: Int
        get() = Chittagong20DayPlan.TOTAL_TASKS

    val totalCompletedDays: Int
        get() = Chittagong20DayPlan.days.count { isDayCompleted(it.dayNumber) }

    val totalDays: Int
        get() = Chittagong20DayPlan.TOTAL_DAYS

    val overallPercent: Int
        get() = if (totalTasks == 0) 0 else ((totalCompletedTasks * 100) / totalTasks).coerceIn(0, 100)
}

object Chittagong20DayPlan {
    const val TOTAL_DAYS = 20
    const val TASKS_PER_DAY = 4
    const val TOTAL_TASKS = TOTAL_DAYS * TASKS_PER_DAY

    private fun buildDay(
        day: Int,
        unit: String,
        qb1Title: String,
        qb2Title: String,
        mt1Title: String,
        mt2Title: String
    ): PlanDaySpec {
        val label = "Day ${day.toString().padStart(2, '0')}"
        return PlanDaySpec(
            dayNumber = day,
            dayLabel = label,
            unitCode = unit,
            tasks = listOf(
                PlanTaskSpec(day, 1, "qb1", unit, PlanTaskKind.QUESTION_BANK, qb1Title),
                PlanTaskSpec(day, 2, "qb2", unit, PlanTaskKind.QUESTION_BANK, qb2Title),
                PlanTaskSpec(day, 3, "mt1", unit, PlanTaskKind.MODEL_TEST, mt1Title),
                PlanTaskSpec(day, 4, "mt2", unit, PlanTaskKind.MODEL_TEST, mt2Title)
            )
        )
    }

    val days: List<PlanDaySpec> = listOf(
        // DAY 01 – DAY 10: B ইউনিট
        buildDay(
            day = 1,
            unit = "B",
            qb1Title = "প্রশ্নব্যাংক — ২০২৫-২৬ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০২৪-২৫ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt1Title = "মডেল টেস্ট — ০১ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt2Title = "মডেল টেস্ট — ০২ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট"
        ),
        buildDay(
            day = 2,
            unit = "B",
            qb1Title = "প্রশ্নব্যাংক — ২০২৩-২৪ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০২২-২৩ (Set-A) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt1Title = "মডেল টেস্ট — ০৩ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt2Title = "মডেল টেস্ট — ০৪ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট"
        ),
        buildDay(
            day = 3,
            unit = "B",
            qb1Title = "প্রশ্নব্যাংক — ২০২২-২৩ (Set-B) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০২২-২৩ (Set-C) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt1Title = "মডেল টেস্ট — ০৫ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt2Title = "মডেল টেস্ট — ০৬ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট"
        ),
        buildDay(
            day = 4,
            unit = "B",
            qb1Title = "প্রশ্নব্যাংক — ২০২১-২২ (Shift-1) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০২১-২২ (Shift-2) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt1Title = "মডেল টেস্ট — ০৭ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt2Title = "মডেল টেস্ট — ০৮ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট"
        ),
        buildDay(
            day = 5,
            unit = "B",
            qb1Title = "প্রশ্নব্যাংক — ২০২০-২১ (Shift-1) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০২০-২১ (Shift-2) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt1Title = "মডেল টেস্ট — ০৯ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt2Title = "মডেল টেস্ট — ১০ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট"
        ),
        buildDay(
            day = 6,
            unit = "B",
            qb1Title = "প্রশ্নব্যাংক — ২০২০-২১ (Shift-3) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০২০-২১ (B-1) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt1Title = "মডেল টেস্ট — ১১ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt2Title = "মডেল টেস্ট — ১২ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট"
        ),
        buildDay(
            day = 7,
            unit = "B",
            qb1Title = "প্রশ্নব্যাংক — ২০১৯-২০ (সকাল) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০১৯-২০ (বিকাল) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt1Title = "মডেল টেস্ট — ১৩ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt2Title = "মডেল টেস্ট — ১৪ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট"
        ),
        buildDay(
            day = 8,
            unit = "B",
            qb1Title = "প্রশ্নব্যাংক — ২০১৮-১৯ (সকাল) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০১৮-১৯ (বিকাল) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt1Title = "মডেল টেস্ট — ১৫ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt2Title = "মডেল টেস্ট — ১৬ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট"
        ),
        buildDay(
            day = 9,
            unit = "B",
            qb1Title = "প্রশ্নব্যাংক — ২০১৭-১৮ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০১৬-১৭ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt1Title = "মডেল টেস্ট — ১৭ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt2Title = "মডেল টেস্ট — ১৮ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট"
        ),
        buildDay(
            day = 10,
            unit = "B",
            qb1Title = "প্রশ্নব্যাংক — ২০১৫-১৬ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০১৪-১৫ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt1Title = "মডেল টেস্ট — ১৯ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট",
            mt2Title = "মডেল টেস্ট — ২০ — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট"
        ),
        // DAY 11 – DAY 20: D ইউনিট
        buildDay(
            day = 11,
            unit = "D",
            qb1Title = "প্রশ্নব্যাংক — ২০২৫-২৬ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০২৪-২৫ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt1Title = "মডেল টেস্ট — ০১ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt2Title = "মডেল টেস্ট — ০২ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট"
        ),
        buildDay(
            day = 12,
            unit = "D",
            qb1Title = "প্রশ্নব্যাংক — ২০২৩-২৪ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০২২-২৩ (Set-2) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt1Title = "মডেল টেস্ট — ০৩ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt2Title = "মডেল টেস্ট — ০৪ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট"
        ),
        buildDay(
            day = 13,
            unit = "D",
            qb1Title = "প্রশ্নব্যাংক — ২০২২-২৩ (Set-1) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০২২-২৩ (Set-3) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt1Title = "মডেল টেস্ট — ০৫ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt2Title = "মডেল টেস্ট — ০৬ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট"
        ),
        buildDay(
            day = 14,
            unit = "D",
            qb1Title = "প্রশ্নব্যাংক — ২০২১-২২ (Shift-1) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০২১-২২ (Shift-2) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt1Title = "মডেল টেস্ট — ০৭ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt2Title = "মডেল টেস্ট — ০৮ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট"
        ),
        buildDay(
            day = 15,
            unit = "D",
            qb1Title = "প্রশ্নব্যাংক — ২০২০-২১ (Shift-1) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০২০-২১ (Shift-2) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt1Title = "মডেল টেস্ট — ০৯ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt2Title = "মডেল টেস্ট — ১০ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট"
        ),
        buildDay(
            day = 16,
            unit = "D",
            qb1Title = "প্রশ্নব্যাংক — ২০২০-২১ (Shift-3) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০২০-২১ (Shift-4) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt1Title = "মডেল টেস্ট — ১১ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt2Title = "মডেল টেস্ট — ১২ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট"
        ),
        buildDay(
            day = 17,
            unit = "D",
            qb1Title = "প্রশ্নব্যাংক — ২০১৯-২০ (সকাল) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০১৯-২০ (বিকাল) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt1Title = "মডেল টেস্ট — ১৩ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt2Title = "মডেল টেস্ট — ১৪ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট"
        ),
        buildDay(
            day = 18,
            unit = "D",
            qb1Title = "প্রশ্নব্যাংক — ২০১৮-১৯ (সকাল) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০১৮-১৯ (বিকাল) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt1Title = "মডেল টেস্ট — ১৫ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt2Title = "মডেল টেস্ট — ১৬ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট"
        ),
        buildDay(
            day = 19,
            unit = "D",
            qb1Title = "প্রশ্নব্যাংক — ২০১৭-১৮ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০১৬-১৭ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt1Title = "মডেল টেস্ট — ১৭ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt2Title = "মডেল টেস্ট — ১৮ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট"
        ),
        buildDay(
            day = 20,
            unit = "D",
            qb1Title = "প্রশ্নব্যাংক — ২০১৫-১৬ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            qb2Title = "প্রশ্নব্যাংক — ২০১৪-১৫ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt1Title = "মডেল টেস্ট — ১৯ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট",
            mt2Title = "মডেল টেস্ট — ২০ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট"
        )
    )

    val allTasks: List<PlanTaskSpec> = days.flatMap { it.tasks }

    private val tasksByDayMap: Map<Int, PlanDaySpec> = days.associateBy { it.dayNumber }
    private val tasksByTitleMap: Map<String, PlanTaskSpec> = allTasks.associateBy { it.exactTitle }
    private val tasksByKeyMap: Map<String, PlanTaskSpec> = allTasks.associateBy { it.taskKey }

    fun dayFor(dayNumber: Int): PlanDaySpec? = tasksByDayMap[dayNumber]

    fun taskFor(dayNumber: Int, slotCode: String): PlanTaskSpec? {
        val norm = slotCode.lowercase()
        return dayFor(dayNumber)?.tasks?.firstOrNull { it.slotCode == norm }
    }

    fun findTaskByKey(taskKey: String): PlanTaskSpec? = tasksByKeyMap[taskKey]

    fun findTaskByExactTitle(title: String): PlanTaskSpec? {
        val trimmed = title.trim()
        return tasksByTitleMap[trimmed]
            ?: allTasks.firstOrNull { trimmed.startsWith(it.exactTitle) || trimmed.contains(it.exactTitle) }
    }

    fun unitCodeForPlanDay(dayNumber: Int): String =
        if (dayNumber in 11..20) "D" else "B"

    fun resolveFileUnitCode(file: VaultFile): String {
        val fn = file.fileName.lowercase()
        val title = file.title.lowercase()
        val isUnitD = Regex("_d_(qb|mt)").containsMatchIn(fn) ||
            Regex("_d\\d+_d_").containsMatchIn(fn) ||
            (Regex("slot_d\\d+_(qb2|mt2)__").containsMatchIn(fn) && !fn.contains("_b_")) ||
            fn.contains("d_unit") || fn.contains("unit_d") ||
            title.contains("ডি ইউনিট") || title.contains("d unit") || title.contains("d-unit") ||
            title.contains("d ইউনিট")
        return if (isUnitD) "D" else "B"
    }

    fun resolveFileDayNumber(file: VaultFile): Int {
        if (file.dayNumber in 1..22) return file.dayNumber.toInt()
        val match = Regex("slot_d(\\d+)_").find(file.fileName.lowercase())
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 22) ?: 0
    }

    fun fileBelongsToPlanDay(file: VaultFile, daySpec: PlanDaySpec): Boolean {
        val fDay = resolveFileDayNumber(file)
        val fUnit = resolveFileUnitCode(file)
        if (daySpec.tasks.any { file.title.trim() == it.exactTitle }) return true
        if (fDay == daySpec.dayNumber && fUnit == daySpec.unitCode) return true
        // Preserve previously uploaded D-unit files stored under legacy Days 1..10 inside Plan Days 11..20
        if (daySpec.unitCode == "D" && fUnit == "D" && fDay in 1..10 && (fDay + 10) == daySpec.dayNumber) {
            return true
        }
        return false
    }

    fun mapFilesToPlanDay(
        daySpec: PlanDaySpec,
        allQbMtFiles: List<VaultFile>
    ): Pair<Map<String, VaultFile>, List<VaultFile>> {
        val dayFiles = allQbMtFiles.filter { fileBelongsToPlanDay(it, daySpec) }
        val assigned = linkedMapOf<String, VaultFile>()
        val remaining = dayFiles.toMutableList()
        val uLower = daySpec.unitCode.lowercase()
        val legacyDay = if (daySpec.unitCode == "D" && daySpec.dayNumber in 11..20) daySpec.dayNumber - 10 else daySpec.dayNumber

        // 1. Exact task title match
        daySpec.tasks.forEach { task ->
            val hit = remaining.firstOrNull { it.title.trim() == task.exactTitle }
            if (hit != null) {
                assigned[task.slotCode] = hit
                remaining.remove(hit)
            }
        }

        // 2. Exact slot_d{day}_{unit}_{slot}__ or legacy D-unit slot_d{day-10}_d_{slot}__ match
        daySpec.tasks.forEach { task ->
            if (task.slotCode !in assigned) {
                val hit = remaining.firstOrNull { f ->
                    val fn = f.fileName.lowercase()
                    fn.startsWith("slot_d${daySpec.dayNumber}_${uLower}_${task.slotCode}__") ||
                        (daySpec.unitCode == "D" && fn.startsWith("slot_d${legacyDay}_d_${task.slotCode}__"))
                }
                if (hit != null) {
                    assigned[task.slotCode] = hit
                    remaining.remove(hit)
                }
            }
        }

        // 3. Legacy slot alias match (qb1/mt1 for B, qb2/mt2 for D)
        val legacyAliases = if (daySpec.unitCode == "D") {
            mapOf("qb1" to "qb2", "mt1" to "mt2")
        } else {
            mapOf("qb1" to "qb1", "mt1" to "mt1")
        }
        legacyAliases.forEach { (slot, alias) ->
            if (slot !in assigned) {
                val hit = remaining.firstOrNull { f ->
                    val fn = f.fileName.lowercase()
                    fn.startsWith("slot_d${daySpec.dayNumber}_${alias}__") ||
                        (daySpec.unitCode == "D" && fn.startsWith("slot_d${legacyDay}_${alias}__"))
                }
                if (hit != null) {
                    assigned[slot] = hit
                    remaining.remove(hit)
                }
            }
        }

        // 4. Filename / title hint match
        daySpec.tasks.forEach { task ->
            if (task.slotCode !in assigned) {
                val hit = remaining.firstOrNull { f ->
                    val fn = f.fileName.lowercase()
                    val t = f.title.lowercase()
                    when (task.slotCode) {
                        "qb1" -> fn.contains("_qb1") || t.contains("প্রশ্নব্যাংক ১") || t.contains("প্রশ্ন ব্যাংক ১") || t.contains("qb-1") || t.contains("qb1")
                        "qb2" -> fn.contains("_qb2") || t.contains("প্রশ্নব্যাংক ২") || t.contains("প্রশ্ন ব্যাংক ২") || t.contains("qb-2") || t.contains("qb2")
                        "mt1" -> fn.contains("_mt1") || t.contains("মডেল টেস্ট ১") || t.contains("mt-1") || t.contains("mt1")
                        "mt2" -> fn.contains("_mt2") || t.contains("মডেল টেস্ট ২") || t.contains("mt-2") || t.contains("mt2")
                        else -> false
                    }
                }
                if (hit != null) {
                    assigned[task.slotCode] = hit
                    remaining.remove(hit)
                }
            }
        }

        // 5. Category fallback so leftover untagged files in that day appear in open matching slots
        val leftover = remaining.toList()
        remaining.clear()
        leftover.forEach { file ->
            val candidates = if (file.category == VaultCategory.MODEL_TEST.name) {
                listOf("mt1", "mt2")
            } else {
                listOf("qb1", "qb2")
            }
            val openSlot = candidates.firstOrNull { it !in assigned }
            if (openSlot != null) {
                assigned[openSlot] = file
            } else {
                remaining.add(file)
            }
        }

        return assigned to remaining
    }
}
