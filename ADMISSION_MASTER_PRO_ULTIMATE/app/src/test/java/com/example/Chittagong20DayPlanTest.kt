package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.StudentExtrasStore
import com.example.data.model.Chittagong20DayPlan
import com.example.data.model.PlanTaskKind
import com.example.data.model.StudyPlanProgressSnapshot
import com.example.data.model.VaultCategory
import com.example.data.model.VaultFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Chittagong20DayPlanTest {

    @Test
    fun `plan has 20 sequential days and 80 exact verbatim tasks`() {
        assertEquals(20, Chittagong20DayPlan.days.size)
        assertEquals(80, Chittagong20DayPlan.allTasks.size)
        assertEquals(80, Chittagong20DayPlan.allTasks.map { it.exactTitle }.distinct().size)
        assertEquals(80, Chittagong20DayPlan.allTasks.map { it.taskKey }.distinct().size)

        Chittagong20DayPlan.days.forEachIndexed { idx, day ->
            val expectedDayNum = idx + 1
            val expectedLabel = "Day ${expectedDayNum.toString().padStart(2, '0')}"
            val expectedUnit = if (expectedDayNum <= 10) "B" else "D"

            assertEquals(expectedDayNum, day.dayNumber)
            assertEquals(expectedLabel, day.dayLabel)
            assertEquals(expectedUnit, day.unitCode)
            assertEquals(4, day.tasks.size)

            assertEquals(PlanTaskKind.QUESTION_BANK, day.tasks[0].kind)
            assertEquals(PlanTaskKind.QUESTION_BANK, day.tasks[1].kind)
            assertEquals(PlanTaskKind.MODEL_TEST, day.tasks[2].kind)
            assertEquals(PlanTaskKind.MODEL_TEST, day.tasks[3].kind)

            day.tasks.forEach { task ->
                assertTrue(task.exactTitle.contains("চট্টগ্রাম বিশ্ববিদ্যালয়"))
                assertTrue(task.exactTitle.contains("$expectedUnit ইউনিট"))
            }
        }
    }

    @Test
    fun `exact critical day entries match user schedule verbatim`() {
        val day6 = Chittagong20DayPlan.dayFor(6)!!
        assertEquals("প্রশ্নব্যাংক — ২০২০-২১ (B-1) — চট্টগ্রাম বিশ্ববিদ্যালয় — B ইউনিট", day6.tasks[1].exactTitle)

        val day12 = Chittagong20DayPlan.dayFor(12)!!
        assertEquals("প্রশ্নব্যাংক — ২০২৩-২৪ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট", day12.tasks[0].exactTitle)
        assertEquals("প্রশ্নব্যাংক — ২০২২-২৩ (Set-2) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট", day12.tasks[1].exactTitle)

        val day13 = Chittagong20DayPlan.dayFor(13)!!
        assertEquals("প্রশ্নব্যাংক — ২০২২-২৩ (Set-1) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট", day13.tasks[0].exactTitle)
        assertEquals("প্রশ্নব্যাংক — ২০২২-২৩ (Set-3) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট", day13.tasks[1].exactTitle)

        val day16 = Chittagong20DayPlan.dayFor(16)!!
        assertEquals("প্রশ্নব্যাংক — ২০২০-২১ (Shift-4) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট", day16.tasks[1].exactTitle)

        val day20 = Chittagong20DayPlan.dayFor(20)!!
        assertEquals("মডেল টেস্ট — ২০ — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট", day20.tasks[3].exactTitle)
    }

    @Test
    fun `progress snapshot computes per-day and overall completion accurately`() {
        val d1 = Chittagong20DayPlan.dayFor(1)!!
        val snapshot = StudyPlanProgressSnapshot(
            completedTaskKeys = setOf(d1.tasks[0].taskKey, d1.tasks[1].taskKey, d1.tasks[2].taskKey, d1.tasks[3].taskKey),
            inProgressTaskKeys = setOf(d1.tasks[0].taskKey, "d02_qb1")
        )

        assertTrue(snapshot.isDayCompleted(1))
        assertEquals(100, snapshot.dayProgressPercent(1))
        assertFalse(snapshot.isInProgress(d1.tasks[0].taskKey))
        assertTrue(snapshot.isInProgress("d02_qb1"))
        assertEquals(1, snapshot.totalCompletedDays)
        assertEquals(4, snapshot.totalCompletedTasks)
        assertEquals(5, snapshot.overallPercent)
    }

    @Test
    fun `legacy unit D day 1 files map cleanly into Plan Day 11 without data loss`() {
        val legacyDFile = VaultFile(
            id = "vf_legacy_d1",
            title = "ডি ইউনিট প্রশ্নব্যাংক ১",
            fileName = "slot_d1_d_qb1__paper.json",
            category = VaultCategory.QUESTION_BANK.name,
            dayNumber = 1
        )
        val day1 = Chittagong20DayPlan.dayFor(1)!!
        val day11 = Chittagong20DayPlan.dayFor(11)!!

        assertFalse(Chittagong20DayPlan.fileBelongsToPlanDay(legacyDFile, day1))
        assertTrue(Chittagong20DayPlan.fileBelongsToPlanDay(legacyDFile, day11))

        val (slotMap, extra) = Chittagong20DayPlan.mapFilesToPlanDay(day11, listOf(legacyDFile))
        assertEquals("vf_legacy_d1", slotMap["qb1"]?.id)
        assertTrue(extra.isEmpty())
    }

    @Test
    fun `student extras store persists study plan progress across fresh instances`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val uid = "test_plan_user_${System.currentTimeMillis()}"
        val store1 = StudentExtrasStore(context, uid)

        store1.markStudyPlanTaskStarted("d01_qb1")
        store1.setStudyPlanTaskCompleted("d01_qb2", true)
        store1.setStudyPlanTaskCompleted("d01_qb1", true)

        val store2 = StudentExtrasStore(context, uid)
        val restored = store2.getStudyPlanProgress()
        assertTrue(restored.isCompleted("d01_qb1"))
        assertTrue(restored.isCompleted("d01_qb2"))
        assertFalse(restored.isInProgress("d01_qb1"))
        assertEquals(50, restored.dayProgressPercent(1))

        val taskLookup = Chittagong20DayPlan.findTaskByExactTitle(
            "প্রশ্নব্যাংক — ২০২২-২৩ (Set-2) — চট্টগ্রাম বিশ্ববিদ্যালয় — D ইউনিট"
        )
        assertNotNull(taskLookup)
        assertEquals("d12_qb2", taskLookup?.taskKey)
    }
}
