package dev.routinedonut

import dev.routinedonut.domain.model.*
import dev.routinedonut.notification.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ReminderTest {
    @Test
    fun customIntervalMustFitInRemainingTime() {
        assertTrue(item.canSnooze(item.finish.minusMinutes(11), 10))
        assertFalse(item.canSnooze(item.finish.minusMinutes(10), 10))
    }

    private val day = LocalDate.of(2026, 12, 13)
    private val plan = Plan("기타 연습", day, 1140, 1230, 0)
    private val now = day.atTime(19, 0)
    private val item = pieces(listOf(plan), day).single()

    @Test
    fun displaysRangeAndDuration() {
        assertEquals("19:00 – 20:30 · 1시간 30분", item.timeSummary(testText))
    }

    @Test
    fun promptsReflectTheSchedule() {
        val first = plan.copy(id = "a", start = 600, end = 660, completed = setOf(day))
        val last = plan.copy(id = "c", start = 1300, end = 1350)
        val plans = listOf(first, plan, last)
        val items = pieces(plans, day)
        assertTrue(testText(items.first().prompt(plans, false)).contains("첫 일정"))
        assertTrue(testText(items[1].prompt(plans, false)).contains("앞 일정"))
        assertTrue(testText(items.last().prompt(plans, false)).contains("마지막 일정"))
        assertTrue(testText(items.last().prompt(plans, true)).contains("다시"))
    }

    @Test
    fun repeatedCheckOnlyCompletesTheSelectedPlan() {
        val other = plan.copy(id = "other")
        val result = completeReminder(listOf(plan, other), item.reminderId, now)
        assertEquals(setOf(day), result.first().completed)
        assertEquals(other, result.last())
        assertEquals(result, completeReminder(result, item.reminderId, now))
        assertNull(result.activeReminder(item.reminderId, now))
    }

    @Test
    fun snoozeMustArriveBeforeFinish() {
        assertTrue(item.canSnooze(item.finish.minusMinutes(6)))
        assertFalse(item.canSnooze(item.finish.minusMinutes(5)))
        assertFalse(item.canSnooze(now.minusMinutes(1)))
    }

    @Test
    fun expiredDeletedAndMovedRemindersAreIgnored() {
        assertNull(emptyList<Plan>().activeReminder(item.reminderId, now))
        assertNull(listOf(plan).activeReminder(item.reminderId, item.finish))
        assertNull(listOf(plan.copy(end = 1210)).activeReminder(item.reminderId, now))
    }

    @Test
    fun snoozeAcrossMidnightKeepsTheOriginalCompletionDate() {
        val night = listOf(plan.copy(start = 1438, end = 30))
        val before = pieces(night, day).single()
        val after = day.plusDays(1).atTime(0, 3)
        assertEquals("23:58 – 다음 날 00:30 · 32분", before.timeSummary(testText))
        assertNotNull(night.activeReminder(before.reminderId, after))
        assertEquals(
            setOf(day),
            completeReminder(night, before.reminderId, after).single().completed,
        )
    }
}
