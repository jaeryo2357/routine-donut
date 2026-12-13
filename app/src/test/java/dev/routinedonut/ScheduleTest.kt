package dev.routinedonut

import dev.routinedonut.domain.model.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ScheduleTest {
    private val d = LocalDate.of(2026, 12, 13)
    private val p = Plan("기타", d, 1200, 1260, 0)

    @Test
    fun parse() {
        assertEquals(561, parseClock("9:21"))
        assertEquals(1439, parseClock("2359"))
        assertNull(parseClock("24:00"))
        assertNull(parseClock("13:65"))
    }

    @Test
    fun dial() {
        assertEquals(
            listOf(0, 360, 720, 1080),
            listOf(
                polarMinute(0f, -1f),
                polarMinute(1f, 0f),
                polarMinute(0f, 1f),
                polarMinute(-1f, 0f),
            ),
        )
    }

    @Test
    fun overnight() {
        val night = p.copy(start = 1380, end = 420)
        val plans = listOf(night.toggle(d, d.atTime(23, 10)))
        val a = pieces(plans, d).single()
        val b = pieces(plans, d.plusDays(1)).single()
        assertEquals(DAY, a.to)
        assertEquals(0, b.from)
        assertEquals(a.key, b.key)
        assertTrue(b.done)
        assertFalse(b.active(d.plusDays(1).atTime(7, 0)))
    }

    @Test
    fun touchingAndNested() {
        val day =
            pieces(listOf(p, p.copy(start = 1220, end = 1240), p.copy(start = 1240, end = 1280)), d)
        assertEquals(listOf(0, 1, 1), day.map { it.lane })
    }

    @Test
    fun repeatedAndSkipped() {
        val r = p.copy(days = setOf(7), except = setOf(d.plusWeeks(1)))
        assertTrue(r.occurs(d))
        assertFalse(r.occurs(d.minusWeeks(1)))
        assertFalse(r.occurs(d.plusDays(1)))
        assertFalse(r.occurs(d.plusWeeks(1)))
        assertTrue(r.occurs(d.plusWeeks(2)))
    }

    @Test
    fun checkAtStartOnly() {
        assertEquals(p, p.toggle(d, d.atTime(19, 59)))
        val checked = p.toggle(d, d.atTime(20, 0))
        assertTrue(d in checked.completed)
        assertEquals(p, checked.toggle(d, d.atTime(22, 0)))
    }

    @Test
    fun durationAcrossMidnight() {
        assertEquals("1시간 30분", testText.durationText(1380, 30))
        assertEquals("1시간", testText.durationText(1380, 0))
        assertEquals("1분", testText.durationText(0, 1))
    }
}
