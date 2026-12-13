package dev.routinedonut

import dev.routinedonut.domain.model.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class RepeatTest {
    private val monday = LocalDate.of(2026, 12, 28)
    private val weekly = Plan("연습", monday, 900, 930, 0, setOf(1, 3))
    private val alternate = weekly.copy(everyOtherWeek = true)

    @Test
    fun weeklyDefault() {
        assertTrue(weekly.occurs(monday.plusWeeks(1)))
        assertEquals("매주 월·수", testText.repeatLabel(weekly))
    }

    @Test
    fun crossesYearInTwoWeekSteps() {
        assertEquals(
            listOf(0L, 2L, 14L, 16L).map { monday.plusDays(it) },
            alternate.occurrencesFrom(monday).take(4).toList(),
        )
        assertEquals("격주 월·수", testText.repeatLabel(alternate))
    }

    @Test
    fun firstMatchingWeekWhenAddedOnSunday() {
        val p = alternate.copy(first = monday.minusDays(1), anchor = monday.minusDays(1))
        assertTrue(p.occurs(monday))
        assertFalse(p.occurs(monday.plusWeeks(1)))
    }

    @Test
    fun skipDoesNotShiftFollowingWeeks() {
        val p = alternate.copy(days = setOf(1), except = setOf(monday.plusWeeks(2)))
        assertEquals(monday.plusWeeks(4), p.occurrencesFrom(monday.plusDays(1)).first())
    }

    @Test
    fun changeToAlternateFromSelectedWeek() {
        val p = alternate.copy(anchor = monday.plusWeeks(1))
        assertFalse(p.occurs(monday))
        assertTrue(p.occurs(monday.plusWeeks(1)))
        assertTrue(p.occurs(monday.plusWeeks(3)))
    }

    @Test
    fun pastOneOffHasNoNextDate() {
        assertNull(weekly.copy(days = emptySet()).occurrencesFrom(monday.plusDays(1)).firstOrNull())
    }

    @Test
    fun monthAndMidnight() {
        val p = alternate.copy(start = 1380, end = 60, days = setOf(1))
        assertTrue(pieces(listOf(p), monday.plusDays(8)).isEmpty())
        assertEquals(monday.plusDays(14), pieces(listOf(p), monday.plusDays(15)).single().origin)
        val m = MonthRecord(YearMonth.of(2027, 1), monday.atStartOfDay(), listOf(p))
        assertEquals(2, m.upcoming)
    }
}
