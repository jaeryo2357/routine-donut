package dev.routinedonut

import dev.routinedonut.domain.model.*
import dev.routinedonut.presentation.home.dayTitle
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class MonthRecordTest {
    private val day = LocalDate.of(2026, 12, 13)
    private val month = YearMonth.from(day)
    private val now = day.atTime(12, 0)
    private val plan = Plan("휴식", day, 720, 780, 0, completed = setOf(day))

    @Test
    fun countsStartsThroughCurrentMinute() {
        val r =
            MonthRecord(
                month,
                now,
                listOf(plan, plan.copy(start = 721), plan.copy(first = day.plusDays(1))),
            )
        assertEquals(1, r.due)
        assertEquals(100, r.percent)
    }

    @Test
    fun countsOccurrencesInsteadOfAveragingDays() {
        val r =
            MonthRecord(
                month,
                now,
                listOf(
                    plan,
                    plan.copy(
                        title = "독서",
                        first = day.minusDays(1),
                        days = (1..7).toSet(),
                        completed = emptySet(),
                    ),
                ),
            )
        assertEquals(33, r.percent)
        assertEquals(2, r.days[12].due)
        assertEquals(1, r.days[12].done)
        assertEquals(0, r.days[11].done)
    }

    @Test
    fun respectsSingleDayException() {
        val r = MonthRecord(month, now, listOf(plan.copy(days = setOf(7), except = setOf(day))))
        assertNull(r.percent)
    }

    @Test
    fun midnightCountsOnlyInStartMonth() {
        val prev = day.withDayOfMonth(1).minusDays(1)
        val overnight =
            listOf(plan.copy(first = prev, start = 1380, end = 360, completed = setOf(prev)))
        assertEquals(1, MonthRecord(month.minusMonths(1), now, overnight).done)
        assertEquals(0, MonthRecord(month, now, overnight).due)
    }

    @Test
    fun includesLeapDayAndSundayOffset() {
        val feb = MonthRecord(YearMonth.of(2024, 2), now, emptyList())
        assertEquals(29, feb.days.size)
        assertEquals(4, feb.offset)
        assertEquals(0, MonthRecord(YearMonth.of(2026, 2), now, emptyList()).offset)
    }

    @Test
    fun nextYearPlansAreVisibleWithoutAffectingProgress() {
        val january = month.plusMonths(1)
        val r = MonthRecord(january, now, listOf(plan.copy(first = january.atDay(1))))
        assertEquals(1, r.upcoming)
        assertEquals(1, r.days.first().upcoming)
        assertEquals(0, r.due)
        assertNull(r.percent)
    }

    @Test
    fun futureRecurrencesSkipExceptions() {
        val january = month.plusMonths(1)
        val r =
            MonthRecord(
                january,
                now,
                listOf(plan.copy(days = (1..7).toSet(), except = setOf(january.atDay(2)))),
            )
        assertEquals(30, r.upcoming)
        assertEquals(0, r.days[1].upcoming)
    }

    @Test
    fun scheduledOccurrenceMovesIntoProgressAtStartTime() {
        val before = MonthRecord(month, now.minusMinutes(1), listOf(plan))
        val after = MonthRecord(month, now, listOf(plan))
        assertEquals(1, before.upcoming)
        assertEquals(0, after.upcoming)
        assertEquals(1, after.due)
    }

    @Test
    fun onlyTodayInPlannerUsesRelativeTitle() {
        assertEquals("오늘", dayTitle(day, day, false))
        assertEquals("12월 14일 월요일", dayTitle(day.plusDays(1), day, false))
        assertEquals("2026년 12월 13일 (일)", dayTitle(day, day, true))
    }
}
