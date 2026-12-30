package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FocusTimerSchedule
import com.example.data.local.StudentExtrasStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewModelArchitectureTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `auto streak tracks distinct pillars without double counting and caps at 100 percent`() {
        val uid = "new_model_streak_pillars"
        val store = StudentExtrasStore(context, uid)
        val day = 20_500L

        val s1 = store.recordAutoStudyPillar("BANGLA", epochDay = day)
        assertEquals(20, s1.todayPercent)
        assertEquals(1, s1.consecutiveDays)
        assertEquals(setOf("BANGLA"), s1.visitedPillarsToday)

        // Duplicate pillar (case/whitespace variation) must not double-count
        val sDup = store.recordAutoStudyPillar("  bangla ", epochDay = day)
        assertEquals(20, sDup.todayPercent)
        assertEquals(setOf("BANGLA"), sDup.visitedPillarsToday)

        store.recordAutoStudyPillar("ENGLISH", epochDay = day)
        store.recordAutoStudyPillar("GK", epochDay = day)
        store.recordAutoStudyPillar("UNIT_B", epochDay = day)
        val s5 = store.recordAutoStudyPillar("UNIT_D", epochDay = day)
        assertEquals(100, s5.todayPercent)
        assertEquals(5, s5.visitedPillarsToday.size)

        // 6th distinct pillar stays capped at 100%
        val s6 = store.recordAutoStudyPillar("FOCUS_TIMER", epochDay = day)
        assertEquals(100, s6.todayPercent)
        assertEquals(6, s6.visitedPillarsToday.size)

        // Fresh instance reads persisted state
        val reader = StudentExtrasStore(context, uid)
        val persisted = reader.getAutoStreakSnapshot(epochDay = day)
        assertEquals(100, persisted.todayPercent)
        assertEquals(1, persisted.consecutiveDays)
        assertEquals(1, persisted.totalActiveDays)
    }

    @Test
    fun `auto streak increments across consecutive days and resets after gap`() {
        val uid = "new_model_streak_days"
        val store = StudentExtrasStore(context, uid)

        store.recordAutoStudyPillar("BANGLA", epochDay = 20_100L)
        store.recordAutoStudyPillar("ENGLISH", epochDay = 20_101L)
        val day3 = store.recordAutoStudyPillar("UNIT_B", epochDay = 20_102L)
        assertEquals(3, day3.consecutiveDays)
        assertEquals(3, day3.totalActiveDays)

        // Yesterday active still preserves streak on next day before study
        val aliveNextMorning = store.getAutoStreakSnapshot(epochDay = 20_103L)
        assertEquals(3, aliveNextMorning.consecutiveDays)
        assertEquals(0, aliveNextMorning.todayPercent)

        // Gap of 2 days breaks streak
        val broken = store.getAutoStreakSnapshot(epochDay = 20_104L)
        assertEquals(0, broken.consecutiveDays)
        assertEquals(3, broken.totalActiveDays)

        val restarted = store.recordAutoStudyPillar("UNIT_D", epochDay = 20_104L)
        assertEquals(1, restarted.consecutiveDays)
        assertEquals(20, restarted.todayPercent)
        assertEquals(4, restarted.totalActiveDays)
    }

    @Test
    fun `focus timer schedule persists clamps out of range values and formats times`() {
        val uid = "new_model_focus_schedule"
        val writer = StudentExtrasStore(context, uid)

        writer.saveFocusTimerSchedule(
            FocusTimerSchedule(
                focusMinutes = 999,
                breakMinutes = 0,
                startHour = 25,
                startMinute = -5,
                endHour = 21,
                endMinute = 45,
                subjectKey = "UNIT_D",
                autoStartBreak = false
            )
        )

        val reader = StudentExtrasStore(context, uid)
        val clamped = reader.getFocusTimerSchedule()
        assertEquals(240, clamped.focusMinutes)
        assertEquals(1, clamped.breakMinutes)
        assertEquals(23, clamped.startHour)
        assertEquals(0, clamped.startMinute)
        assertEquals(21, clamped.endHour)
        assertEquals(45, clamped.endMinute)
        assertEquals("UNIT_D", clamped.subjectKey)
        assertFalse(clamped.autoStartBreak)
        assertEquals("23:00", clamped.formattedStart())
        assertEquals("21:45", clamped.formattedEnd())
        // Overnight wrap: 23:00 -> 21:45 = 22h 45m = 1365 min
        assertEquals(1365, clamped.scheduledTotalMinutes())

        writer.saveFocusTimerSchedule(
            FocusTimerSchedule(
                focusMinutes = 45,
                breakMinutes = 10,
                startHour = 8,
                startMinute = 30,
                endHour = 10,
                endMinute = 0,
                subjectKey = "UNIT_B",
                autoStartBreak = true
            )
        )
        val normal = reader.getFocusTimerSchedule()
        assertEquals("08:30", normal.formattedStart())
        assertEquals("10:00", normal.formattedEnd())
        assertEquals(90, normal.scheduledTotalMinutes())
        assertTrue(normal.autoStartBreak)
    }
}
