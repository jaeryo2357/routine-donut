package dev.routinedonut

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
    fun copiedPlansAreIndependent() {
        val repeated = p.copy(days = setOf(7), completed = setOf(d), except = setOf(d.plusWeeks(1)))
        val copy = copyCandidates(emptyList(), listOf(repeated), d.plusDays(1)).single()
        assertNotEquals(p.id, copy.id)
        assertTrue(copy.days.isEmpty() && copy.completed.isEmpty() && copy.except.isEmpty())
        assertTrue(copy.occurs(d.plusDays(1)))
    }

    @Test
    fun excludesDuplicateButKeepsOverlaps() {
        val other = p.copy(title = "독서")
        assertEquals(
            listOf("독서"),
            copyCandidates(listOf(p), listOf(p, other, other), d).map { it.title },
        )
    }

    @Test
    fun durationAcrossMidnight() {
        assertEquals("1시간 30분", durationText(1380, 30))
        assertEquals("1시간", durationText(1380, 0))
        assertEquals("1분", durationText(0, 1))
    }
}
